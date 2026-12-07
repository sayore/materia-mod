package com.chipfactory.core.sim;

import com.chipfactory.core.atom.AtomId;
import com.chipfactory.core.board.BeltTopology;
import com.chipfactory.core.board.BoardState;
import com.chipfactory.core.board.CircuitBoard;
import com.chipfactory.core.board.Direction2D;
import com.chipfactory.core.board.EdgePort;
import com.chipfactory.core.board.MicroPos;
import com.chipfactory.core.machine.BeltComponent;
import com.chipfactory.core.machine.FabricatorComponent;
import com.chipfactory.core.machine.MicroComponent;
import com.chipfactory.core.machine.OvenComponent;
import com.chipfactory.core.machine.SifterComponent;
import com.chipfactory.core.machine.SplitterComponent;
import com.chipfactory.core.machine.UndergroundBeltComponent;
import com.chipfactory.core.machine.WasherComponent;
import com.chipfactory.core.power.ElectricalSolution;
import com.chipfactory.core.recipe.CoreRecipeBook;

import java.util.Queue;

/**
 * Deterministic, Minecraft-independent 2D micro-grid simulator for {@link BoardState#UNBAKED} boards.
 */
public final class BoardSimulator {

    private BoardSimulator() {}

    /**
     * Advances an unbaked board by exactly one simulation tick.
     */
    public static void tick(CircuitBoard board, CoreRecipeBook recipes) {
        if (board.state() != BoardState.UNBAKED) {
            return;
        }
        board.incrementTickCounter();
        ElectricalSolution elec = board.electricalSolution();

        // 1. Reset per-tick movement guards & advance belt progress
        int maxBeltMoves = 1;
        for (MicroComponent comp : board.components().values()) {
            if (comp instanceof BeltComponent belt) {
                belt.resetTickFlag();
                belt.advanceProgress();
                if (belt.movesPerTick() > maxBeltMoves) {
                    maxBeltMoves = belt.movesPerTick();
                }
            } else if (comp instanceof SplitterComponent splitter) {
                splitter.resetTickFlag();
            } else if (comp instanceof UndergroundBeltComponent ug) {
                ug.resetTickFlag();
            }
        }

        // 2. Move belts, underground belts & splitters via gap-free fixed-point passes
        runTransportPass(board, 1);
        for (int step = 2; step <= maxBeltMoves; step++) {
            for (MicroComponent comp : board.components().values()) {
                if (comp instanceof BeltComponent belt && belt.movesPerTick() >= step) {
                    belt.resetTickFlag();
                    belt.advanceProgress();
                }
            }
            runTransportPass(board, step);
        }

        // 3. Tick processing machines & emit their ready outputs into the freshly cleared downstream belts
        for (var entry : board.components().entrySet()) {
            MicroPos pos = entry.getKey();
            MicroComponent comp = entry.getValue();
            int ticksToRun = 1;
            if (elec.hasPowerNetwork()) {
                double scale = elec.speedScaleAt(pos);
                if (scale < 0.2) {
                    ticksToRun = 0;
                } else if (scale < 0.8) {
                    ticksToRun = (board.tickCounter() % 2 == 0) ? 1 : 0;
                } else if (scale >= 1.4) {
                    ticksToRun = (board.tickCounter() % 2 == 0) ? 2 : 1;
                }
            }

            if (comp instanceof WasherComponent washer) {
                for (int i = 0; i < ticksToRun; i++) {
                    washer.tick(recipes);
                    tryEmitQueue(board, pos, washer.primaryOutputSide(), washer.primaryOut());
                    tryEmitQueue(board, pos, washer.tailingsOutputSide(), washer.tailingsOut());
                    tryEmitQueue(board, pos, washer.traceOutputSide(), washer.traceOut());
                }
            } else if (comp instanceof SifterComponent sifter) {
                for (int i = 0; i < ticksToRun; i++) {
                    sifter.tick(recipes);
                    tryEmitQueue(board, pos, sifter.primaryOutputSide(), sifter.primaryOut());
                    tryEmitQueue(board, pos, sifter.traceOutputSide(), sifter.traceOut());
                }
            } else if (comp instanceof OvenComponent oven) {
                for (int i = 0; i < ticksToRun; i++) {
                    oven.tick(recipes);
                    tryEmitQueue(board, pos, oven.facing(), oven.outputQueue());
                }
            } else if (comp instanceof FabricatorComponent fab) {
                for (int i = 0; i < ticksToRun; i++) {
                    fab.tick(recipes);
                    tryEmitQueue(board, pos, fab.facing(), fab.outputQueue());
                }
            }
        }

        // 4. Feed atoms from INPUT EdgePorts onto their attached entry micro-tile
        for (EdgePort port : board.ports().values()) {
            if (port.mode() != EdgePort.Mode.INPUT || port.buffer().isEmpty()) {
                continue;
            }
            MicroComponent entryComp = board.componentAt(port.microPos());
            if (entryComp == null) {
                continue;
            }
            AtomId candidate = port.buffer().peekAny();
            if (candidate != null && port.accepts(candidate)) {
                if (entryComp.tryInsert(candidate, port.outerSide())) {
                    port.buffer().extract(candidate, 1L);
                }
            }
        }
    }

    private static void runTransportPass(CircuitBoard board, int step) {
        boolean anyMoved;
        int safetyGuard = board.components().size() + 1;
        do {
            anyMoved = false;
            for (var entry : board.components().entrySet()) {
                MicroPos pos = entry.getKey();
                MicroComponent comp = entry.getValue();
                if (comp instanceof BeltComponent belt && belt.movesPerTick() >= step && belt.isReadyToOutput()) {
                    AtomId atom = belt.heldAtom();
                    if (tryPushOut(board, pos, belt.facing(), atom)) {
                        belt.takeAtom();
                        anyMoved = true;
                    }
                } else if (step == 1 && comp instanceof UndergroundBeltComponent ug && ug.isReadyToOutput()) {
                    AtomId atom = ug.heldAtom();
                    if (ug.mode() == UndergroundBeltComponent.Mode.EXIT) {
                        if (tryPushOut(board, pos, ug.facing(), atom)) {
                            ug.takeAtom();
                            anyMoved = true;
                        }
                    } else {
                        MicroPos exitPos = BeltTopology.findPairedExit(board, pos, ug.facing());
                        if (exitPos != null && board.componentAt(exitPos) instanceof UndergroundBeltComponent exitUg) {
                            if (exitUg.receiveFromUnderground(atom)) {
                                ug.takeAtom();
                                anyMoved = true;
                            }
                        }
                    }
                } else if (step == 1 && comp instanceof SplitterComponent splitter && splitter.isReadyToOutput()) {
                    AtomId atom = splitter.heldAtom();
                    for (Direction2D outDir : splitter.outputPriorityOrder()) {
                        if (tryPushOut(board, pos, outDir, atom)) {
                            splitter.markDispatched();
                            anyMoved = true;
                            break;
                        }
                    }
                }
            }
            safetyGuard--;
        } while (anyMoved && safetyGuard > 0);
    }

    private static void tryEmitQueue(CircuitBoard board, MicroPos pos, Direction2D outSide, Queue<AtomId> queue) {
        if (queue.isEmpty()) {
            return;
        }
        AtomId next = queue.peek();
        if (tryPushOut(board, pos, outSide, next)) {
            queue.poll();
        }
    }

    private static boolean tryPushOut(CircuitBoard board, MicroPos fromPos, Direction2D outDir, AtomId atom) {
        // First check if an OUTPUT EdgePort sits on this exact outer edge
        EdgePort outPort = board.findOutputPort(fromPos, outDir);
        if (outPort != null) {
            if (!outPort.accepts(atom)) {
                return false;
            }
            return outPort.buffer().insert(atom, 1L) == 1L;
        }

        // Otherwise push into the adjacent micro-tile inside the board
        MicroPos targetPos = fromPos.offset(outDir);
        MicroComponent target = board.componentAt(targetPos);
        if (target == null) {
            return false;
        }
        return target.tryInsert(atom, outDir.opposite());
    }
}
