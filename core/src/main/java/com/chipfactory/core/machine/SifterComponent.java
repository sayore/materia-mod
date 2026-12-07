package com.chipfactory.core.machine;

import com.chipfactory.core.atom.AtomId;
import com.chipfactory.core.board.Direction2D;
import com.chipfactory.core.recipe.CoreRecipeBook;

import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Queue;

/**
 * Deterministic tailings Sifter using fractional accumulators (zero RNG).
 *
 * <p>Reprocesses waste tailings (e.g. {@code iron_tailings}, {@code copper_tailings}, {@code gold_tailings})
 * to recover residual primary metal and trace rare metals:
 * <ul>
 *     <li>Input: {@code facing().opposite()}</li>
 *     <li>Primary recovered metal output: {@link #facing()}</li>
 *     <li>Trace rare metal output: {@code facing().rotateCW()}</li>
 * </ul>
 */
public final class SifterComponent implements MicroComponent {

    private static final double EPS = 1e-12;
    private static final int INTERNAL_BUFFER_LIMIT = 16;

    private final Direction2D facing;

    private final Queue<AtomId> inputQueue = new ArrayDeque<>();
    private final Queue<AtomId> primaryOut = new ArrayDeque<>();
    private final Queue<AtomId> traceOut = new ArrayDeque<>();

    private final Map<AtomId, Double> primaryAccumulators = new HashMap<>();
    private final Map<AtomId, Double> traceAccumulators = new HashMap<>();

    private int workTicks = 0;

    public SifterComponent(Direction2D facing) {
        this.facing = Objects.requireNonNull(facing, "facing");
    }

    @Override
    public Type type() {
        return Type.SIFTER;
    }

    @Override
    public Direction2D facing() {
        return facing;
    }

    public Direction2D primaryOutputSide() {
        return facing;
    }

    public Direction2D traceOutputSide() {
        return facing.rotateCW();
    }

    public Queue<AtomId> primaryOut() {
        return primaryOut;
    }

    public Queue<AtomId> traceOut() {
        return traceOut;
    }

    public double primaryCarryover(AtomId inputAtom) {
        return primaryAccumulators.getOrDefault(inputAtom, 0.0);
    }

    public double traceCarryover(AtomId inputAtom) {
        return traceAccumulators.getOrDefault(inputAtom, 0.0);
    }

    public void tick(CoreRecipeBook recipes) {
        if (inputQueue.isEmpty()) {
            return;
        }
        // Stall cleanly if either output queue is saturated (enforces real backpressure).
        if (primaryOut.size() >= INTERNAL_BUFFER_LIMIT
                || traceOut.size() >= INTERNAL_BUFFER_LIMIT) {
            return;
        }

        AtomId next = inputQueue.peek();
        var recipeOpt = recipes.findSifterRecipe(next);
        if (recipeOpt.isEmpty()) {
            // Non-siftable material is discarded cleanly.
            inputQueue.poll();
            workTicks = 0;
            return;
        }

        CoreRecipeBook.SifterRecipe recipe = recipeOpt.get();
        workTicks++;
        if (workTicks < recipe.processingTicks()) {
            return;
        }
        workTicks = 0;
        inputQueue.poll();

        if (recipe.primaryChance() > 0.0) {
            double pAcc = primaryAccumulators.getOrDefault(next, 0.0) + recipe.primaryChance();
            while (pAcc >= 1.0 - EPS) {
                primaryOut.add(recipe.primaryOutput());
                pAcc -= 1.0;
            }
            primaryAccumulators.put(next, Math.max(0.0, pAcc));
        }

        if (recipe.traceChance() > 0.0) {
            double trAcc = traceAccumulators.getOrDefault(next, 0.0) + recipe.traceChance();
            while (trAcc >= 1.0 - EPS) {
                traceOut.add(recipe.traceOutput());
                trAcc -= 1.0;
            }
            traceAccumulators.put(next, Math.max(0.0, trAcc));
        }
    }

    @Override
    public boolean tryInsert(AtomId atom, Direction2D fromSide) {
        Objects.requireNonNull(atom, "atom");
        if (inputQueue.size() >= INTERNAL_BUFFER_LIMIT) {
            return false;
        }
        if (fromSide != facing.opposite()) {
            return false;
        }
        inputQueue.add(atom);
        return true;
    }

    @Override
    public MicroComponent copyClean() {
        return new SifterComponent(facing);
    }
}
