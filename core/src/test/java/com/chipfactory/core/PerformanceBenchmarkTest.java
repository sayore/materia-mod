package com.chipfactory.core;

import com.chipfactory.core.atom.StandardAtoms;
import com.chipfactory.core.board.BlockFootprint;
import com.chipfactory.core.board.BlockPos2D;
import com.chipfactory.core.board.CircuitBoard;
import com.chipfactory.core.board.Direction2D;
import com.chipfactory.core.board.EdgePort;
import com.chipfactory.core.board.MicroPos;
import com.chipfactory.core.machine.BeltComponent;
import com.chipfactory.core.machine.OvenComponent;
import com.chipfactory.core.machine.TrashComponent;
import com.chipfactory.core.machine.WasherComponent;
import com.chipfactory.core.recipe.CoreRecipeBook;
import com.chipfactory.core.sim.BakedBoardRunner;
import com.chipfactory.core.sim.BakedProfile;
import com.chipfactory.core.sim.BoardBaker;
import com.chipfactory.core.sim.BoardSimulator;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class PerformanceBenchmarkTest {

    private static final int BOARD_COUNT = 100;
    private static final int TICKS = 1000;

    private static CircuitBoard createLShapedBoard() {
        BlockFootprint lShape = BlockFootprint.of(List.of(
                new BlockPos2D(0, 0),
                new BlockPos2D(1, 0),
                new BlockPos2D(0, 1)
        ));
        CircuitBoard board = new CircuitBoard(lShape);

        board.addPort(new EdgePort("in_raw_iron", new MicroPos(0, 2), Direction2D.WEST,
                EdgePort.Mode.INPUT, StandardAtoms.RAW_IRON, 4096));
        board.addPort(new EdgePort("out_smelted_iron", new MicroPos(15, 2), Direction2D.EAST,
                EdgePort.Mode.OUTPUT, StandardAtoms.SMELTED_IRON, 512));

        board.placeComponent(new MicroPos(0, 2), new BeltComponent(Direction2D.EAST));
        board.placeComponent(new MicroPos(1, 2), new BeltComponent(Direction2D.EAST));
        board.placeComponent(new MicroPos(2, 2), WasherComponent.level0(Direction2D.EAST));

        board.placeComponent(new MicroPos(3, 2), new BeltComponent(Direction2D.EAST));
        board.placeComponent(new MicroPos(4, 2), new OvenComponent(Direction2D.EAST));
        for (int x = 5; x <= 15; x++) {
            board.placeComponent(new MicroPos(x, 2), new BeltComponent(Direction2D.EAST));
        }

        board.placeComponent(new MicroPos(2, 3), new BeltComponent(Direction2D.SOUTH));
        board.placeComponent(new MicroPos(2, 4), new TrashComponent());

        return board;
    }

    @Test
    void benchmark100UnbakedVs100BakedLShapedBoardsFor1000Ticks() {
        CoreRecipeBook recipes = CoreRecipeBook.createDefault();
        CircuitBoard template = createLShapedBoard();
        BakedProfile profile = BoardBaker.bake(
                template,
                recipes,
                Map.of("in_raw_iron", StandardAtoms.RAW_IRON),
                BoardBaker.BakeConfig.DEFAULT
        );

        // Brief JIT warmup on throwaway boards
        CircuitBoard warmUnbaked = createLShapedBoard();
        warmUnbaked.port("in_raw_iron").buffer().insert(StandardAtoms.RAW_IRON, 200);
        CircuitBoard warmBaked = createLShapedBoard();
        warmBaked.setBaked(profile);
        warmBaked.port("in_raw_iron").buffer().insert(StandardAtoms.RAW_IRON, 200);
        BakedBoardRunner warmRunner = new BakedBoardRunner();
        for (int t = 0; t < 100; t++) {
            BoardSimulator.tick(warmUnbaked, recipes);
            warmRunner.tick(warmBaked);
        }

        // Prepare 100 unbaked boards
        List<CircuitBoard> unbakedBoards = new ArrayList<>(BOARD_COUNT);
        for (int i = 0; i < BOARD_COUNT; i++) {
            CircuitBoard b = createLShapedBoard();
            b.port("in_raw_iron").buffer().insert(StandardAtoms.RAW_IRON, 2000);
            unbakedBoards.add(b);
        }

        // Prepare 100 baked boards + runners
        List<CircuitBoard> bakedBoards = new ArrayList<>(BOARD_COUNT);
        List<BakedBoardRunner> runners = new ArrayList<>(BOARD_COUNT);
        for (int i = 0; i < BOARD_COUNT; i++) {
            CircuitBoard b = createLShapedBoard();
            b.setBaked(profile);
            b.port("in_raw_iron").buffer().insert(StandardAtoms.RAW_IRON, 2000);
            bakedBoards.add(b);
            runners.add(new BakedBoardRunner());
        }

        long unbakedStart = System.nanoTime();
        for (int t = 0; t < TICKS; t++) {
            for (int i = 0; i < BOARD_COUNT; i++) {
                BoardSimulator.tick(unbakedBoards.get(i), recipes);
            }
        }
        long unbakedNanos = System.nanoTime() - unbakedStart;

        long bakedStart = System.nanoTime();
        for (int t = 0; t < TICKS; t++) {
            for (int i = 0; i < BOARD_COUNT; i++) {
                runners.get(i).tick(bakedBoards.get(i));
            }
        }
        long bakedNanos = System.nanoTime() - bakedStart;

        long totalUnbakedOut = 0L;
        long totalBakedOut = 0L;
        for (int i = 0; i < BOARD_COUNT; i++) {
            totalUnbakedOut += unbakedBoards.get(i).port("out_smelted_iron").buffer().amountOf(StandardAtoms.SMELTED_IRON);
            totalBakedOut += bakedBoards.get(i).port("out_smelted_iron").buffer().amountOf(StandardAtoms.SMELTED_IRON);
        }

        double unbakedMs = unbakedNanos / 1_000_000.0;
        double bakedMs = bakedNanos / 1_000_000.0;
        double speedup = unbakedMs / Math.max(0.0001, bakedMs);

        System.out.printf(
                "[Benchmark] %d L-shaped boards x %d ticks: unbaked=%.2f ms (out=%d), baked=%.2f ms (out=%d), speedup=%.2fx%n",
                BOARD_COUNT, TICKS, unbakedMs, totalUnbakedOut, bakedMs, totalBakedOut, speedup
        );

        assertTrue(bakedNanos < unbakedNanos,
                String.format("Expected baked (%.2f ms) to be faster than unbaked (%.2f ms)", bakedMs, unbakedMs));
        assertTrue(totalUnbakedOut >= 900, "Unbaked boards should produce expected smelted_iron, got " + totalUnbakedOut);
        assertTrue(totalBakedOut >= 900, "Baked boards should produce expected smelted_iron, got " + totalBakedOut);
    }
}
