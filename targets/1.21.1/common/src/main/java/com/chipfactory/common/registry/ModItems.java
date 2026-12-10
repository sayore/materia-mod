package com.chipfactory.common.registry;

import com.chipfactory.common.item.ChipBlueprintItem;
import com.chipfactory.common.item.ChipCaseItem;
import com.chipfactory.common.item.ChipWrenchItem;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;

import java.util.function.Supplier;

public final class ModItems {
    public static Supplier<BlockItem> CIRCUIT_BOARD;
    public static Supplier<BlockItem> DISSOLVER;
    public static Supplier<BlockItem> SOLIDIFIER;
    public static Supplier<BlockItem> HEATSINK;
    public static Supplier<ChipWrenchItem> CHIP_WRENCH;
    public static Supplier<ChipBlueprintItem> CHIP_BLUEPRINT;
    public static Supplier<ChipCaseItem> CHIP_CASE;
    public static Supplier<Item> TIER1_WASHER_PART;
    public static Supplier<Item> TIER2_WASHER_PART;

    private ModItems() {}

    public static void init(
            Supplier<BlockItem> circuitBoard,
            Supplier<BlockItem> dissolver,
            Supplier<BlockItem> solidifier,
            Supplier<BlockItem> heatsink,
            Supplier<ChipWrenchItem> chipWrench,
            Supplier<ChipBlueprintItem> chipBlueprint,
            Supplier<ChipCaseItem> chipCase,
            Supplier<Item> tier1WasherPart,
            Supplier<Item> tier2WasherPart
    ) {
        CIRCUIT_BOARD = circuitBoard;
        DISSOLVER = dissolver;
        SOLIDIFIER = solidifier;
        HEATSINK = heatsink;
        CHIP_WRENCH = chipWrench;
        CHIP_BLUEPRINT = chipBlueprint;
        CHIP_CASE = chipCase;
        TIER1_WASHER_PART = tier1WasherPart;
        TIER2_WASHER_PART = tier2WasherPart;
    }
}
