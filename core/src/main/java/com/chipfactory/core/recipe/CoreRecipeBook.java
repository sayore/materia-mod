package com.chipfactory.core.recipe;

import com.chipfactory.core.atom.AtomId;
import com.chipfactory.core.atom.StandardAtoms;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * Pure, Minecraft-independent recipe registry used by micro-machines inside CircuitBoards.
 * Platform adapters (NeoForge datapacks, etc.) populate or extend this book at runtime.
 */
public final class CoreRecipeBook {

    public record WasherRecipe(
            AtomId input,
            AtomId primaryOutput,
            AtomId tailingsOutput,
            AtomId traceOutput,
            double traceChance,
            int minTierForTrace
    ) {
        public WasherRecipe {
            Objects.requireNonNull(input, "input");
            Objects.requireNonNull(primaryOutput, "primaryOutput");
            Objects.requireNonNull(tailingsOutput, "tailingsOutput");
        }
    }

    public record OvenRecipe(AtomId input, AtomId output, int processingTicks) {
        public OvenRecipe {
            Objects.requireNonNull(input, "input");
            Objects.requireNonNull(output, "output");
            if (processingTicks <= 0) {
                throw new IllegalArgumentException("processingTicks must be > 0");
            }
        }
    }

    public record FabricatorRecipe(String id, Map<AtomId, Integer> inputs, AtomId output, int processingTicks) {
        public FabricatorRecipe {
            Objects.requireNonNull(id, "id");
            Objects.requireNonNull(inputs, "inputs");
            Objects.requireNonNull(output, "output");
            if (inputs.isEmpty()) {
                throw new IllegalArgumentException("FabricatorRecipe must require at least one input");
            }
            if (processingTicks <= 0) {
                throw new IllegalArgumentException("processingTicks must be > 0");
            }
            inputs = Collections.unmodifiableMap(new LinkedHashMap<>(inputs));
        }
    }

    public record SifterRecipe(
            AtomId input,
            AtomId primaryOutput,
            double primaryChance,
            AtomId traceOutput,
            double traceChance,
            int processingTicks
    ) {
        public SifterRecipe {
            Objects.requireNonNull(input, "input");
            Objects.requireNonNull(primaryOutput, "primaryOutput");
            Objects.requireNonNull(traceOutput, "traceOutput");
            if (primaryChance < 0.0 || primaryChance > 1.0) {
                throw new IllegalArgumentException("primaryChance must be in [0, 1]");
            }
            if (traceChance < 0.0 || traceChance > 1.0) {
                throw new IllegalArgumentException("traceChance must be in [0, 1]");
            }
            if (processingTicks <= 0) {
                throw new IllegalArgumentException("processingTicks must be > 0");
            }
        }
    }

    private final Map<AtomId, WasherRecipe> washerRecipes = new LinkedHashMap<>();
    private final Map<AtomId, OvenRecipe> ovenRecipes = new LinkedHashMap<>();
    private final Map<String, FabricatorRecipe> fabricatorRecipes = new LinkedHashMap<>();
    private final Map<AtomId, SifterRecipe> sifterRecipes = new LinkedHashMap<>();

    public void registerWasher(WasherRecipe recipe) {
        washerRecipes.put(recipe.input(), recipe);
    }

    public void registerOven(OvenRecipe recipe) {
        ovenRecipes.put(recipe.input(), recipe);
    }

    public void registerFabricator(FabricatorRecipe recipe) {
        fabricatorRecipes.put(recipe.id(), recipe);
    }

    public void registerSifter(SifterRecipe recipe) {
        sifterRecipes.put(recipe.input(), recipe);
    }

    public Optional<WasherRecipe> findWasherRecipe(AtomId input) {
        return Optional.ofNullable(washerRecipes.get(input));
    }

    public Optional<OvenRecipe> findOvenRecipe(AtomId input) {
        return Optional.ofNullable(ovenRecipes.get(input));
    }

    public Optional<FabricatorRecipe> findFabricatorRecipe(String id) {
        return Optional.ofNullable(fabricatorRecipes.get(id));
    }

    public Optional<SifterRecipe> findSifterRecipe(AtomId input) {
        return Optional.ofNullable(sifterRecipes.get(input));
    }

    /**
     * Creates the built-in default progression recipes (Iron, Gold, Copper chains + Tier Washer fabrication).
     */
    public static CoreRecipeBook createDefault() {
        CoreRecipeBook book = new CoreRecipeBook();

        // Washing chains (Level 0 = 1% yield, higher tiers boost yield & unlock trace metals)
        book.registerWasher(new WasherRecipe(
                StandardAtoms.RAW_IRON,
                StandardAtoms.PURIFIED_IRON,
                StandardAtoms.IRON_TAILINGS,
                StandardAtoms.PURIFIED_GOLD,
                0.002,
                1
        ));
        book.registerWasher(new WasherRecipe(
                StandardAtoms.RAW_GOLD,
                StandardAtoms.PURIFIED_GOLD,
                StandardAtoms.GOLD_TAILINGS,
                StandardAtoms.PURIFIED_COPPER,
                0.003,
                1
        ));
        book.registerWasher(new WasherRecipe(
                StandardAtoms.RAW_COPPER,
                StandardAtoms.PURIFIED_COPPER,
                StandardAtoms.COPPER_TAILINGS,
                StandardAtoms.PURIFIED_GOLD,
                0.001,
                1
        ));
        book.registerWasher(new WasherRecipe(
                StandardAtoms.RAW_SILICATE,
                StandardAtoms.PURIFIED_SILICON,
                StandardAtoms.SILICATE_TAILINGS,
                StandardAtoms.PURIFIED_COPPER,
                0.002,
                1
        ));
        book.registerWasher(new WasherRecipe(
                StandardAtoms.RAW_REDSTONE,
                StandardAtoms.CONDUCTIVE_REDSTONE,
                StandardAtoms.REDSTONE_TAILINGS,
                StandardAtoms.PURIFIED_GOLD,
                0.002,
                1
        ));
        book.registerWasher(new WasherRecipe(
                StandardAtoms.RAW_CARBON,
                StandardAtoms.PURIFIED_CARBON,
                StandardAtoms.CARBON_TAILINGS,
                StandardAtoms.PURIFIED_IRON,
                0.001,
                1
        ));

        // Oven recipes (purified atom -> ingot/wafer-ready smelted atom)
        book.registerOven(new OvenRecipe(StandardAtoms.PURIFIED_IRON, StandardAtoms.SMELTED_IRON, 4));
        book.registerOven(new OvenRecipe(StandardAtoms.PURIFIED_GOLD, StandardAtoms.SMELTED_GOLD, 4));
        book.registerOven(new OvenRecipe(StandardAtoms.PURIFIED_COPPER, StandardAtoms.SMELTED_COPPER, 4));
        book.registerOven(new OvenRecipe(StandardAtoms.PURIFIED_SILICON, StandardAtoms.SILICON_WAFER, 6));
        book.registerOven(new OvenRecipe(StandardAtoms.RAW_STEEL, StandardAtoms.SMELTED_STEEL, 6));

        // Component & alloy fabrication inside chips
        book.registerFabricator(new FabricatorRecipe(
                "chipfactory:tier1_washer_part",
                Map.of(StandardAtoms.PURIFIED_IRON, 4, StandardAtoms.PURIFIED_COPPER, 2),
                StandardAtoms.TIER1_WASHER_PART,
                20
        ));
        book.registerFabricator(new FabricatorRecipe(
                "chipfactory:tier2_washer_part",
                Map.of(StandardAtoms.PURIFIED_IRON, 6, StandardAtoms.PURIFIED_GOLD, 4),
                StandardAtoms.TIER2_WASHER_PART,
                40
        ));
        book.registerFabricator(new FabricatorRecipe(
                "chipfactory:raw_steel",
                Map.of(StandardAtoms.PURIFIED_IRON, 2, StandardAtoms.PURIFIED_CARBON, 2),
                StandardAtoms.RAW_STEEL,
                16
        ));
        book.registerFabricator(new FabricatorRecipe(
                "chipfactory:micro_circuit",
                Map.of(StandardAtoms.SILICON_WAFER, 2, StandardAtoms.CONDUCTIVE_REDSTONE, 2, StandardAtoms.PURIFIED_COPPER, 2),
                StandardAtoms.MICRO_CIRCUIT,
                24
        ));

        // Tailings sifting recipes (deterministic recovery of primary + trace rare metals)
        book.registerSifter(new SifterRecipe(
                StandardAtoms.IRON_TAILINGS,
                StandardAtoms.PURIFIED_IRON,
                0.02,
                StandardAtoms.PURIFIED_GOLD,
                0.015,
                1
        ));
        book.registerSifter(new SifterRecipe(
                StandardAtoms.COPPER_TAILINGS,
                StandardAtoms.PURIFIED_COPPER,
                0.02,
                StandardAtoms.PURIFIED_GOLD,
                0.015,
                1
        ));
        book.registerSifter(new SifterRecipe(
                StandardAtoms.GOLD_TAILINGS,
                StandardAtoms.PURIFIED_GOLD,
                0.02,
                StandardAtoms.PURIFIED_COPPER,
                0.015,
                1
        ));
        book.registerSifter(new SifterRecipe(
                StandardAtoms.SILICATE_TAILINGS,
                StandardAtoms.PURIFIED_SILICON,
                0.02,
                StandardAtoms.PURIFIED_COPPER,
                0.01,
                1
        ));
        book.registerSifter(new SifterRecipe(
                StandardAtoms.REDSTONE_TAILINGS,
                StandardAtoms.CONDUCTIVE_REDSTONE,
                0.02,
                StandardAtoms.PURIFIED_GOLD,
                0.01,
                1
        ));
        book.registerSifter(new SifterRecipe(
                StandardAtoms.CARBON_TAILINGS,
                StandardAtoms.PURIFIED_CARBON,
                0.02,
                StandardAtoms.PURIFIED_IRON,
                0.01,
                1
        ));

        return book;
    }
}
