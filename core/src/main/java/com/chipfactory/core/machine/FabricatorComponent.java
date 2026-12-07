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
 * Multi-input Micro-Fabricator that combines multiple atom types into higher-tier chip components
 * (e.g. purified_iron + purified_gold -> tier2_washer_part).
 */
public final class FabricatorComponent implements MicroComponent {

    private static final int PER_INGREDIENT_LIMIT = 32;
    private static final int OUTPUT_LIMIT = 8;

    private final Direction2D facing;
    private final String recipeId;
    private final Map<AtomId, Integer> storedInputs = new HashMap<>();
    private final Queue<AtomId> outputQueue = new ArrayDeque<>();
    private int workTicks = 0;

    public FabricatorComponent(Direction2D facing, String recipeId) {
        this.facing = Objects.requireNonNull(facing, "facing");
        this.recipeId = Objects.requireNonNull(recipeId, "recipeId");
    }

    @Override
    public Type type() {
        return Type.FABRICATOR;
    }

    @Override
    public Direction2D facing() {
        return facing;
    }

    public String recipeId() {
        return recipeId;
    }

    public Queue<AtomId> outputQueue() {
        return outputQueue;
    }

    public void tick(CoreRecipeBook recipes) {
        if (outputQueue.size() >= OUTPUT_LIMIT) {
            return;
        }
        var recipeOpt = recipes.findFabricatorRecipe(recipeId);
        if (recipeOpt.isEmpty()) {
            return;
        }
        CoreRecipeBook.FabricatorRecipe recipe = recipeOpt.get();
        for (var req : recipe.inputs().entrySet()) {
            if (storedInputs.getOrDefault(req.getKey(), 0) < req.getValue()) {
                workTicks = 0;
                return;
            }
        }
        workTicks++;
        if (workTicks >= recipe.processingTicks()) {
            workTicks = 0;
            for (var req : recipe.inputs().entrySet()) {
                storedInputs.merge(req.getKey(), -req.getValue(), Integer::sum);
            }
            outputQueue.add(recipe.output());
        }
    }

    @Override
    public boolean tryInsert(AtomId atom, Direction2D fromSide) {
        if (fromSide == facing) {
            return false;
        }
        int current = storedInputs.getOrDefault(Objects.requireNonNull(atom, "atom"), 0);
        if (current >= PER_INGREDIENT_LIMIT) {
            return false;
        }
        storedInputs.put(atom, current + 1);
        return true;
    }

    @Override
    public MicroComponent copyClean() {
        return new FabricatorComponent(facing, recipeId);
    }
}
