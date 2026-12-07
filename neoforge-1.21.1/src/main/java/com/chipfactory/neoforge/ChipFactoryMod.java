package com.chipfactory.neoforge;

import com.chipfactory.core.recipe.CoreRecipeBook;
import com.chipfactory.neoforge.command.DemoSetupCommand;
import com.chipfactory.neoforge.data.ChipFactoryRecipeReloadListener;
import com.chipfactory.neoforge.network.ModNetworking;
import com.chipfactory.neoforge.registry.ModBlockEntities;
import com.chipfactory.neoforge.registry.ModBlocks;
import com.chipfactory.neoforge.registry.ModItems;
import com.mojang.logging.LogUtils;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.AddReloadListenerEvent;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.slf4j.Logger;

/**
 * NeoForge 1.21.1 entrypoint for Factory on a Chip ({@code chipfactory}).
 */
@Mod(ChipFactoryMod.MOD_ID)
public final class ChipFactoryMod {

    public static final String MOD_ID = "chipfactory";
    public static final Logger LOGGER = LogUtils.getLogger();

    public static final DeferredRegister<CreativeModeTab> CREATIVE_TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, MOD_ID);

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> MAIN_TAB =
            CREATIVE_TABS.register("main", () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.chipfactory.main"))
                    .icon(() -> ModItems.CIRCUIT_BOARD.get().getDefaultInstance())
                    .displayItems((params, output) -> {
                        output.accept(ModItems.CIRCUIT_BOARD.get());
                        output.accept(ModItems.DISSOLVER.get());
                        output.accept(ModItems.SOLIDIFIER.get());
                        output.accept(ModItems.HEATSINK.get());
                        output.accept(ModItems.CHIP_WRENCH.get());
                        output.accept(ModItems.CHIP_BLUEPRINT.get());
                        output.accept(ModItems.CHIP_CASE.get());
                        output.accept(ModItems.TIER1_WASHER_PART.get());
                        output.accept(ModItems.TIER2_WASHER_PART.get());
                    })
                    .build());

    public ChipFactoryMod(IEventBus modEventBus) {
        ModBlocks.BLOCKS.register(modEventBus);
        ModItems.ITEMS.register(modEventBus);
        ModBlockEntities.BLOCK_ENTITIES.register(modEventBus);
        CREATIVE_TABS.register(modEventBus);

        modEventBus.addListener(this::registerCapabilities);
        modEventBus.addListener(ModNetworking::registerPayloads);
        NeoForge.EVENT_BUS.addListener((RegisterCommandsEvent e) -> DemoSetupCommand.register(e.getDispatcher()));
        NeoForge.EVENT_BUS.addListener((AddReloadListenerEvent e) -> e.addListener(new ChipFactoryRecipeReloadListener()));
        LOGGER.info("Factory on a Chip ({}) initialized (NeoForge 1.21.1)", MOD_ID);
    }

    public static CoreRecipeBook recipes() {
        return ChipFactoryRecipeReloadListener.activeRecipes();
    }

    private void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(
                Capabilities.ItemHandler.BLOCK,
                ModBlockEntities.DISSOLVER.get(),
                (be, side) -> be.itemHandler()
        );
        event.registerBlockEntity(
                Capabilities.ItemHandler.BLOCK,
                ModBlockEntities.SOLIDIFIER.get(),
                (be, side) -> be.itemHandler()
        );
        event.registerBlockEntity(
                Capabilities.EnergyStorage.BLOCK,
                ModBlockEntities.CIRCUIT_BOARD.get(),
                (be, side) -> {
                    var leader = be.resolveLeader();
                    return leader != null ? leader.energyStorage() : null;
                }
        );
    }
}
