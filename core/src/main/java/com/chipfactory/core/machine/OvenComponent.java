package com.chipfactory.core.machine;

import com.chipfactory.core.atom.AtomId;
import com.chipfactory.core.board.Direction2D;
import com.chipfactory.core.recipe.CoreRecipeBook;

import java.util.ArrayDeque;
import java.util.Objects;
import java.util.Queue;

/**
 * Micro-Oven that smelts purified atoms (e.g. {@code purified_iron} -> {@code smelted_iron}).
 */
public final class OvenComponent implements MicroComponent {

    private static final int BUFFER_LIMIT = 8;

    private final Direction2D facing;
    private final Queue<AtomId> inputQueue = new ArrayDeque<>();
    private final Queue<AtomId> outputQueue = new ArrayDeque<>();
    private int workTicks = 0;

    public OvenComponent(Direction2D facing) {
        this.facing = Objects.requireNonNull(facing, "facing");
    }

    @Override
    public Type type() {
        return Type.OVEN;
    }

    @Override
    public Direction2D facing() {
        return facing;
    }

    public Queue<AtomId> outputQueue() {
        return outputQueue;
    }

    public void tick(CoreRecipeBook recipes) {
        if (inputQueue.isEmpty() || outputQueue.size() >= BUFFER_LIMIT) {
            return;
        }
        AtomId next = inputQueue.peek();
        var recipeOpt = recipes.findOvenRecipe(next);
        if (recipeOpt.isEmpty()) {
            return;
        }
        CoreRecipeBook.OvenRecipe recipe = recipeOpt.get();
        workTicks++;
        if (workTicks >= recipe.processingTicks()) {
            workTicks = 0;
            inputQueue.poll();
            outputQueue.add(recipe.output());
        }
    }

    @Override
    public boolean tryInsert(AtomId atom, Direction2D fromSide) {
        if (fromSide == facing || inputQueue.size() >= BUFFER_LIMIT) {
            return false;
        }
        inputQueue.add(Objects.requireNonNull(atom, "atom"));
        return true;
    }

    @Override
    public MicroComponent copyClean() {
        return new OvenComponent(facing);
    }
}
