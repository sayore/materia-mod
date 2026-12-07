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
 * Tiered percentage-based Washer using deterministic fractional accumulators (zero RNG exploits!).
 *
 * <p>Example: Level 0 Washer (1% yield) processing 256 {@code raw_iron} atoms accumulates
 * {@code 256 * 0.01 = 2.56} purified iron -> emits 2 purified iron and keeps 0.56 carryover
 * so the next 256-atom batch emits 3 (exact 2.56 average, 100% deterministic for baking).
 *
 * <p>Port layout:
 * <ul>
 *     <li>Primary purified output: {@link #facing()}</li>
 *     <li>Tailings (waste/slag) output: {@code facing().rotateCW()}</li>
 *     <li>Trace byproduct output (Tier 1+): {@code facing().rotateCCW()}</li>
 * </ul>
 */
public final class WasherComponent implements MicroComponent {

    private static final double EPS = 1e-12;
    private static final int INTERNAL_BUFFER_LIMIT = 16;

    private final Direction2D facing;
    private final int tier;
    private final double yieldRate;
    private final int ticksPerAtom;

    private final Queue<AtomId> inputQueue = new ArrayDeque<>();
    private final Queue<AtomId> primaryOut = new ArrayDeque<>();
    private final Queue<AtomId> tailingsOut = new ArrayDeque<>();
    private final Queue<AtomId> traceOut = new ArrayDeque<>();

    private final Map<AtomId, Double> primaryAccumulators = new HashMap<>();
    private final Map<AtomId, Double> tailingsAccumulators = new HashMap<>();
    private final Map<AtomId, Double> traceAccumulators = new HashMap<>();

    private int workTicks = 0;

    public WasherComponent(Direction2D facing, int tier, double yieldRate, int ticksPerAtom) {
        this.facing = Objects.requireNonNull(facing, "facing");
        if (tier < 0) {
            throw new IllegalArgumentException("tier must be >= 0");
        }
        if (yieldRate <= 0.0 || yieldRate > 1.0) {
            throw new IllegalArgumentException("yieldRate must be in (0, 1]");
        }
        if (ticksPerAtom <= 0) {
            throw new IllegalArgumentException("ticksPerAtom must be > 0");
        }
        this.tier = tier;
        this.yieldRate = yieldRate;
        this.ticksPerAtom = ticksPerAtom;
    }

    /** Level 0 starter washer: 1% deterministic extraction rate. */
    public static WasherComponent level0(Direction2D facing) {
        return new WasherComponent(facing, 0, 0.01, 1);
    }

    /** Level 1 upgraded washer: 2.5% extraction rate + unlocks trace metals. */
    public static WasherComponent level1(Direction2D facing) {
        return new WasherComponent(facing, 1, 0.025, 1);
    }

    /** Level 2 upgraded washer (crafted from Iron + Gold atoms): 5% extraction rate. */
    public static WasherComponent level2(Direction2D facing) {
        return new WasherComponent(facing, 2, 0.05, 1);
    }

    @Override
    public Type type() {
        return Type.WASHER;
    }

    @Override
    public Direction2D facing() {
        return facing;
    }

    public int tier() {
        return tier;
    }

    public double yieldRate() {
        return yieldRate;
    }

    public Direction2D primaryOutputSide() {
        return facing;
    }

    public Direction2D tailingsOutputSide() {
        return facing.rotateCW();
    }

    public Direction2D traceOutputSide() {
        return facing.rotateCCW();
    }

    public Queue<AtomId> primaryOut() {
        return primaryOut;
    }

    public Queue<AtomId> tailingsOut() {
        return tailingsOut;
    }

    public Queue<AtomId> traceOut() {
        return traceOut;
    }

    public double primaryCarryover(AtomId inputAtom) {
        return primaryAccumulators.getOrDefault(inputAtom, 0.0);
    }

    public void tick(CoreRecipeBook recipes) {
        if (inputQueue.isEmpty()) {
            return;
        }
        // Stall cleanly if any output queue is saturated (enforces real backpressure!).
        if (primaryOut.size() >= INTERNAL_BUFFER_LIMIT
                || tailingsOut.size() >= INTERNAL_BUFFER_LIMIT
                || traceOut.size() >= INTERNAL_BUFFER_LIMIT) {
            return;
        }

        AtomId next = inputQueue.peek();
        var recipeOpt = recipes.findWasherRecipe(next);
        if (recipeOpt.isEmpty()) {
            // Unwashable atom passes straight through as tailings.
            inputQueue.poll();
            tailingsOut.add(next);
            return;
        }

        workTicks++;
        if (workTicks < ticksPerAtom) {
            return;
        }
        workTicks = 0;
        inputQueue.poll();

        CoreRecipeBook.WasherRecipe recipe = recipeOpt.get();

        // Deterministic primary yield accumulation
        double pAcc = primaryAccumulators.getOrDefault(next, 0.0) + yieldRate;
        while (pAcc >= 1.0 - EPS) {
            primaryOut.add(recipe.primaryOutput());
            pAcc -= 1.0;
        }
        primaryAccumulators.put(next, Math.max(0.0, pAcc));

        // Conservation of mass: remainder becomes tailings
        double tAcc = tailingsAccumulators.getOrDefault(next, 0.0) + (1.0 - yieldRate);
        while (tAcc >= 1.0 - EPS) {
            tailingsOut.add(recipe.tailingsOutput());
            tAcc -= 1.0;
        }
        tailingsAccumulators.put(next, Math.max(0.0, tAcc));

        // Optional trace metal extraction for Tier >= minTierForTrace
        if (recipe.traceOutput() != null && tier >= recipe.minTierForTrace() && recipe.traceChance() > 0.0) {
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
        // Accept from back side (opposite of primary output).
        if (fromSide != facing.opposite()) {
            return false;
        }
        inputQueue.add(atom);
        return true;
    }

    @Override
    public MicroComponent copyClean() {
        return new WasherComponent(facing, tier, yieldRate, ticksPerAtom);
    }
}
