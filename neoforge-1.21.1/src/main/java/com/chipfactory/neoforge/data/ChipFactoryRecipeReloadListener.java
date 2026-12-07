package com.chipfactory.neoforge.data;

import com.chipfactory.core.atom.AtomId;
import com.chipfactory.core.recipe.CoreRecipeBook;
import com.chipfactory.neoforge.ChipFactoryMod;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.GsonHelper;
import net.minecraft.util.profiling.ProfilerFiller;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Datapack JSON reload listener for {@code data/<namespace>/chipfactory_recipes/*.json}.
 *
 * <p>Starts from {@link CoreRecipeBook#createDefault()} and layers all valid datapack
 * washer, oven, and fabricator recipes on top during every server/datapack reload.
 */
public final class ChipFactoryRecipeReloadListener extends SimpleJsonResourceReloadListener {

    public static final String DIRECTORY = "chipfactory_recipes";

    private static final Gson GSON = new GsonBuilder()
            .setPrettyPrinting()
            .disableHtmlEscaping()
            .create();

    private static volatile CoreRecipeBook activeRecipes = CoreRecipeBook.createDefault();

    public ChipFactoryRecipeReloadListener() {
        super(GSON, DIRECTORY);
    }

    /**
     * Returns the live recipe book populated by the most recent datapack reload
     * (or {@link CoreRecipeBook#createDefault()} before the first reload).
     */
    public static CoreRecipeBook activeRecipes() {
        return activeRecipes;
    }

    @Override
    protected void apply(
            Map<ResourceLocation, JsonElement> entries,
            ResourceManager resourceManager,
            ProfilerFiller profiler
    ) {
        CoreRecipeBook book = CoreRecipeBook.createDefault();
        int washerCount = 0;
        int ovenCount = 0;
        int fabricatorCount = 0;

        List<Map.Entry<ResourceLocation, JsonElement>> sorted = new ArrayList<>(entries.entrySet());
        sorted.sort(Comparator.comparing(Map.Entry::getKey));

        for (Map.Entry<ResourceLocation, JsonElement> entry : sorted) {
            ResourceLocation id = entry.getKey();
            JsonElement element = entry.getValue();
            if (!element.isJsonObject()) {
                ChipFactoryMod.LOGGER.warn("Skipping chipfactory recipe {}: root element is not a JSON object", id);
                continue;
            }

            JsonObject json = element.getAsJsonObject();
            try {
                String type = GsonHelper.getAsString(json, "type");
                switch (type) {
                    case "chipfactory:washer" -> {
                        book.registerWasher(parseWasher(json));
                        washerCount++;
                    }
                    case "chipfactory:oven" -> {
                        book.registerOven(parseOven(json));
                        ovenCount++;
                    }
                    case "chipfactory:fabricator" -> {
                        book.registerFabricator(parseFabricator(id, json));
                        fabricatorCount++;
                    }
                    default -> ChipFactoryMod.LOGGER.warn(
                            "Skipping chipfactory recipe {}: unknown type '{}'", id, type
                    );
                }
            } catch (Exception e) {
                ChipFactoryMod.LOGGER.error("Failed to parse chipfactory recipe {}: {}", id, e.getMessage());
            }
        }

        activeRecipes = book;
        ChipFactoryMod.LOGGER.info(
                "Loaded chipfactory datapack recipes: {} washer, {} oven, {} fabricator",
                washerCount, ovenCount, fabricatorCount
        );
    }

    private static CoreRecipeBook.WasherRecipe parseWasher(JsonObject json) {
        AtomId input = AtomId.parse(GsonHelper.getAsString(json, "input"));
        AtomId primary = AtomId.parse(GsonHelper.getAsString(json, "primary"));
        AtomId tailings = AtomId.parse(GsonHelper.getAsString(json, "tailings"));
        AtomId trace = null;
        if (json.has("trace") && !json.get("trace").isJsonNull()) {
            trace = AtomId.parse(GsonHelper.getAsString(json, "trace"));
        }
        double traceChance = GsonHelper.getAsDouble(json, "trace_chance", 0.0);
        int minTier = GsonHelper.getAsInt(json, "min_tier", 0);
        return new CoreRecipeBook.WasherRecipe(input, primary, tailings, trace, traceChance, minTier);
    }

    private static CoreRecipeBook.OvenRecipe parseOven(JsonObject json) {
        AtomId input = AtomId.parse(GsonHelper.getAsString(json, "input"));
        AtomId output = AtomId.parse(GsonHelper.getAsString(json, "output"));
        int ticks = GsonHelper.getAsInt(json, "ticks");
        return new CoreRecipeBook.OvenRecipe(input, output, ticks);
    }

    private static CoreRecipeBook.FabricatorRecipe parseFabricator(ResourceLocation fileId, JsonObject json) {
        String recipeId = GsonHelper.getAsString(json, "id", fileId.toString());
        JsonObject inputsObj = GsonHelper.getAsJsonObject(json, "inputs");
        Map<AtomId, Integer> inputs = new LinkedHashMap<>();
        for (Map.Entry<String, JsonElement> entry : inputsObj.entrySet()) {
            AtomId atomId = AtomId.parse(entry.getKey());
            int count = GsonHelper.convertToInt(entry.getValue(), "inputs." + entry.getKey());
            if (count <= 0) {
                throw new IllegalArgumentException("Fabricator input count must be > 0 for " + atomId);
            }
            inputs.put(atomId, count);
        }
        AtomId output = AtomId.parse(GsonHelper.getAsString(json, "output"));
        int ticks = GsonHelper.getAsInt(json, "ticks");
        return new CoreRecipeBook.FabricatorRecipe(recipeId, inputs, output, ticks);
    }
}
