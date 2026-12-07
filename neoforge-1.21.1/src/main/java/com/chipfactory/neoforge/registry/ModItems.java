package com.chipfactory.neoforge.registry;

import com.chipfactory.neoforge.ChipFactoryMod;
import com.chipfactory.neoforge.item.ChipBlueprintItem;
import com.chipfactory.neoforge.item.ChipCaseItem;
import com.chipfactory.neoforge.item.ChipWrenchItem;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModItems {

    private ModItems() {}

    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(ChipFactoryMod.MOD_ID);

    public static final DeferredItem<BlockItem> CIRCUIT_BOARD =
            ITEMS.registerSimpleBlockItem("circuit_board", ModBlocks.CIRCUIT_BOARD);

    public static final DeferredItem<BlockItem> DISSOLVER =
            ITEMS.registerSimpleBlockItem("dissolver", ModBlocks.DISSOLVER);

    public static final DeferredItem<BlockItem> SOLIDIFIER =
            ITEMS.registerSimpleBlockItem("solidifier", ModBlocks.SOLIDIFIER);

    public static final DeferredItem<BlockItem> HEATSINK =
            ITEMS.registerSimpleBlockItem("heatsink", ModBlocks.HEATSINK);

    public static final DeferredItem<ChipWrenchItem> CHIP_WRENCH = ITEMS.register(
            "chip_wrench",
            () -> new ChipWrenchItem(new Item.Properties().stacksTo(1))
    );

    public static final DeferredItem<ChipBlueprintItem> CHIP_BLUEPRINT = ITEMS.register(
            "chip_blueprint",
            () -> new ChipBlueprintItem(new Item.Properties().stacksTo(1))
    );

    public static final DeferredItem<ChipCaseItem> CHIP_CASE = ITEMS.register(
            "chip_case",
            () -> new ChipCaseItem(new Item.Properties().stacksTo(1))
    );

    public static final DeferredItem<Item> TIER1_WASHER_PART = ITEMS.registerSimpleItem("tier1_washer_part");

    public static final DeferredItem<Item> TIER2_WASHER_PART = ITEMS.registerSimpleItem("tier2_washer_part");
}
