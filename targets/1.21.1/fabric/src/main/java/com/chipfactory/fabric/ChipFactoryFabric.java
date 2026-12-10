package com.chipfactory.fabric;

import com.chipfactory.common.ChipFactoryMod;
import com.chipfactory.common.block.CircuitBoardBlock;
import com.chipfactory.common.block.DissolverBlock;
import com.chipfactory.common.block.HeatsinkBlock;
import com.chipfactory.common.block.SolidifierBlock;
import com.chipfactory.common.blockentity.CircuitBoardBlockEntity;
import com.chipfactory.common.blockentity.DissolverBlockEntity;
import com.chipfactory.common.blockentity.SolidifierBlockEntity;
import com.chipfactory.common.command.DemoSetupCommand;
import com.chipfactory.common.data.ChipFactoryRecipeReloadListener;
import com.chipfactory.common.item.ChipBlueprintItem;
import com.chipfactory.common.item.ChipCaseItem;
import com.chipfactory.common.item.ChipWrenchItem;
import com.chipfactory.common.network.ModNetworking;
import com.chipfactory.common.platform.ChipFactoryPlatform;
import com.chipfactory.common.registry.ModBlockEntities;
import com.chipfactory.common.registry.ModBlocks;
import com.chipfactory.common.registry.ModItems;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.fabric.api.resource.IdentifiableResourceReloadListener;
import net.fabricmc.fabric.api.resource.ResourceManagerHelper;
import net.fabricmc.fabric.api.transfer.v1.item.InventoryStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.packs.PackType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import team.reborn.energy.api.EnergyStorage;

import java.util.function.Consumer;

public final class ChipFactoryFabric implements ModInitializer {
    private static Consumer<CustomPacketPayload> clientSender = p -> {};

    public static void setClientSender(Consumer<CustomPacketPayload> sender) {
        clientSender = sender;
    }

    @Override
    public void onInitialize() {
        CircuitBoardBlock circuitBoard = Registry.register(BuiltInRegistries.BLOCK, id("circuit_board"),
                new CircuitBoardBlock(BlockBehaviour.Properties.of()
                        .mapColor(MapColor.COLOR_GREEN).strength(2.5F, 6.0F).sound(SoundType.METAL).noOcclusion()));
        DissolverBlock dissolver = Registry.register(BuiltInRegistries.BLOCK, id("dissolver"),
                new DissolverBlock(BlockBehaviour.Properties.of()
                        .mapColor(MapColor.METAL).strength(3.0F, 6.0F).sound(SoundType.METAL)));
        SolidifierBlock solidifier = Registry.register(BuiltInRegistries.BLOCK, id("solidifier"),
                new SolidifierBlock(BlockBehaviour.Properties.of()
                        .mapColor(MapColor.METAL).strength(3.0F, 6.0F).sound(SoundType.METAL)));
        HeatsinkBlock heatsink = Registry.register(BuiltInRegistries.BLOCK, id("heatsink"),
                new HeatsinkBlock(BlockBehaviour.Properties.of()
                        .mapColor(MapColor.COLOR_LIGHT_GRAY).strength(2.0F, 4.0F).sound(SoundType.METAL)));

        BlockItem circuitBoardItem = Registry.register(BuiltInRegistries.ITEM, id("circuit_board"),
                new BlockItem(circuitBoard, new Item.Properties()));
        BlockItem dissolverItem = Registry.register(BuiltInRegistries.ITEM, id("dissolver"),
                new BlockItem(dissolver, new Item.Properties()));
        BlockItem solidifierItem = Registry.register(BuiltInRegistries.ITEM, id("solidifier"),
                new BlockItem(solidifier, new Item.Properties()));
        BlockItem heatsinkItem = Registry.register(BuiltInRegistries.ITEM, id("heatsink"),
                new BlockItem(heatsink, new Item.Properties()));
        ChipWrenchItem chipWrench = Registry.register(BuiltInRegistries.ITEM, id("chip_wrench"),
                new ChipWrenchItem(new Item.Properties().stacksTo(1)));
        ChipBlueprintItem chipBlueprint = Registry.register(BuiltInRegistries.ITEM, id("chip_blueprint"),
                new ChipBlueprintItem(new Item.Properties().stacksTo(1)));
        ChipCaseItem chipCase = Registry.register(BuiltInRegistries.ITEM, id("chip_case"),
                new ChipCaseItem(new Item.Properties().stacksTo(1)));
        Item tier1Part = Registry.register(BuiltInRegistries.ITEM, id("tier1_washer_part"), new Item(new Item.Properties()));
        Item tier2Part = Registry.register(BuiltInRegistries.ITEM, id("tier2_washer_part"), new Item(new Item.Properties()));

        BlockEntityType<CircuitBoardBlockEntity> circuitBoardBe = Registry.register(
                BuiltInRegistries.BLOCK_ENTITY_TYPE, id("circuit_board"),
                BlockEntityType.Builder.of(CircuitBoardBlockEntity::new, circuitBoard).build(null));
        BlockEntityType<DissolverBlockEntity> dissolverBe = Registry.register(
                BuiltInRegistries.BLOCK_ENTITY_TYPE, id("dissolver"),
                BlockEntityType.Builder.of(DissolverBlockEntity::new, dissolver).build(null));
        BlockEntityType<SolidifierBlockEntity> solidifierBe = Registry.register(
                BuiltInRegistries.BLOCK_ENTITY_TYPE, id("solidifier"),
                BlockEntityType.Builder.of(SolidifierBlockEntity::new, solidifier).build(null));

        ModBlocks.init(() -> circuitBoard, () -> dissolver, () -> solidifier, () -> heatsink);
        ModItems.init(() -> circuitBoardItem, () -> dissolverItem, () -> solidifierItem, () -> heatsinkItem,
                () -> chipWrench, () -> chipBlueprint, () -> chipCase, () -> tier1Part, () -> tier2Part);
        ModBlockEntities.init(() -> circuitBoardBe, () -> dissolverBe, () -> solidifierBe);

        Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB, id("main"), FabricItemGroup.builder()
                .title(Component.translatable("itemGroup.chipfactory.main"))
                .icon(() -> circuitBoardItem.getDefaultInstance())
                .displayItems((params, output) -> {
                    output.accept(circuitBoardItem);
                    output.accept(dissolverItem);
                    output.accept(solidifierItem);
                    output.accept(heatsinkItem);
                    output.accept(chipWrench);
                    output.accept(chipBlueprint);
                    output.accept(chipCase);
                    output.accept(tier1Part);
                    output.accept(tier2Part);
                })
                .build());

        ChipFactoryPlatform.setBridge(new ChipFactoryPlatform.Bridge() {
            @Override public void sendToServer(CustomPacketPayload payload) { clientSender.accept(payload); }
            @Override public void sendToTrackingChunk(ServerLevel level, BlockPos pos, CustomPacketPayload payload) {
                for (ServerPlayer p : PlayerLookup.tracking(level, pos)) {
                    ServerPlayNetworking.send(p, payload);
                }
            }
        });

        PayloadTypeRegistry.playC2S().register(ModNetworking.BoardEditPayload.TYPE, ModNetworking.BoardEditPayload.STREAM_CODEC);
        PayloadTypeRegistry.playC2S().register(ModNetworking.BoardToggleBakePayload.TYPE, ModNetworking.BoardToggleBakePayload.STREAM_CODEC);
        PayloadTypeRegistry.playC2S().register(ModNetworking.BoardConfigPayload.TYPE, ModNetworking.BoardConfigPayload.STREAM_CODEC);
        PayloadTypeRegistry.playC2S().register(ModNetworking.BoardUndoPayload.TYPE, ModNetworking.BoardUndoPayload.STREAM_CODEC);
        PayloadTypeRegistry.playS2C().register(ModNetworking.BoardAtomsDeltaPayload.TYPE, ModNetworking.BoardAtomsDeltaPayload.STREAM_CODEC);

        ServerPlayNetworking.registerGlobalReceiver(ModNetworking.BoardEditPayload.TYPE,
                (p, ctx) -> ctx.server().execute(() -> ModNetworking.handleBoardEditOnServer(p, ctx.player())));
        ServerPlayNetworking.registerGlobalReceiver(ModNetworking.BoardToggleBakePayload.TYPE,
                (p, ctx) -> ctx.server().execute(() -> ModNetworking.handleToggleBakeOnServer(p, ctx.player())));
        ServerPlayNetworking.registerGlobalReceiver(ModNetworking.BoardConfigPayload.TYPE,
                (p, ctx) -> ctx.server().execute(() -> ModNetworking.handleBoardConfigOnServer(p, ctx.player())));
        ServerPlayNetworking.registerGlobalReceiver(ModNetworking.BoardUndoPayload.TYPE,
                (p, ctx) -> ctx.server().execute(() -> ModNetworking.handleBoardUndoOnServer(p, ctx.player())));

        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, env) ->
                DemoSetupCommand.register(dispatcher));

        ResourceManagerHelper.get(PackType.SERVER_DATA).registerReloadListener(new FabricRecipeReloadListener());

        ItemStorage.SIDED.registerForBlockEntity(InventoryStorage::of, dissolverBe);
        ItemStorage.SIDED.registerForBlockEntity(InventoryStorage::of, solidifierBe);
        EnergyStorage.SIDED.registerForBlockEntity((be, side) -> {
            CircuitBoardBlockEntity leader = be.resolveLeader();
            if (leader == null) return null;
            return new EnergyStorage() {
                @Override public boolean supportsInsertion() { return true; }
                @Override public boolean supportsExtraction() { return false; }
                @Override public long insert(long maxAmount, TransactionContext transaction) {
                    int canAccept = leader.receiveEnergy((int) Math.min(Integer.MAX_VALUE, maxAmount), true);
                    if (canAccept > 0) {
                        transaction.addCloseCallback((t, result) -> {
                            if (result.wasCommitted()) leader.receiveEnergy(canAccept, false);
                        });
                    }
                    return canAccept;
                }
                @Override public long extract(long maxAmount, TransactionContext transaction) { return 0; }
                @Override public long getAmount() { return leader.getStoredEnergy(); }
                @Override public long getCapacity() { return CircuitBoardBlockEntity.MAX_ENERGY; }
            };
        }, circuitBoardBe);
    }

    private static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(ChipFactoryMod.MOD_ID, path);
    }

    private static final class FabricRecipeReloadListener extends ChipFactoryRecipeReloadListener
            implements IdentifiableResourceReloadListener {
        @Override
        public ResourceLocation getFabricId() {
            return id("chipfactory_recipes");
        }
    }
}
