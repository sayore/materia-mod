package com.chipfactory.neoforge;

import com.chipfactory.common.ChipFactoryMod;
import com.chipfactory.common.block.CircuitBoardBlock;
import com.chipfactory.common.block.DissolverBlock;
import com.chipfactory.common.block.HeatsinkBlock;
import com.chipfactory.common.block.SolidifierBlock;
import com.chipfactory.common.blockentity.CircuitBoardBlockEntity;
import com.chipfactory.common.blockentity.DissolverBlockEntity;
import com.chipfactory.common.blockentity.SolidifierBlockEntity;
import com.chipfactory.common.client.ClientHooks;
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
import dev.ryanhcode.sable.companion.SableCompanion;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.energy.IEnergyStorage;
import net.neoforged.neoforge.event.AddReloadListenerEvent;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.items.wrapper.SidedInvWrapper;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

@Mod(ChipFactoryMod.MOD_ID)
public final class ChipFactoryNeoForge {
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(ChipFactoryMod.MOD_ID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(ChipFactoryMod.MOD_ID);
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, ChipFactoryMod.MOD_ID);
    public static final DeferredRegister<CreativeModeTab> CREATIVE_TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, ChipFactoryMod.MOD_ID);

    public static final DeferredBlock<CircuitBoardBlock> CIRCUIT_BOARD = BLOCKS.register("circuit_board",
            () -> new CircuitBoardBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_GREEN).strength(2.5F, 6.0F).sound(SoundType.METAL).noOcclusion()));
    public static final DeferredBlock<DissolverBlock> DISSOLVER = BLOCKS.register("dissolver",
            () -> new DissolverBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL).strength(3.0F, 6.0F).sound(SoundType.METAL)));
    public static final DeferredBlock<SolidifierBlock> SOLIDIFIER = BLOCKS.register("solidifier",
            () -> new SolidifierBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL).strength(3.0F, 6.0F).sound(SoundType.METAL)));
    public static final DeferredBlock<HeatsinkBlock> HEATSINK = BLOCKS.register("heatsink",
            () -> new HeatsinkBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_LIGHT_GRAY).strength(2.0F, 4.0F).sound(SoundType.METAL)));

    public static final DeferredItem<BlockItem> CIRCUIT_BOARD_ITEM = ITEMS.registerSimpleBlockItem("circuit_board", CIRCUIT_BOARD);
    public static final DeferredItem<BlockItem> DISSOLVER_ITEM = ITEMS.registerSimpleBlockItem("dissolver", DISSOLVER);
    public static final DeferredItem<BlockItem> SOLIDIFIER_ITEM = ITEMS.registerSimpleBlockItem("solidifier", SOLIDIFIER);
    public static final DeferredItem<BlockItem> HEATSINK_ITEM = ITEMS.registerSimpleBlockItem("heatsink", HEATSINK);
    public static final DeferredItem<ChipWrenchItem> CHIP_WRENCH = ITEMS.register("chip_wrench",
            () -> new ChipWrenchItem(new Item.Properties().stacksTo(1)));
    public static final DeferredItem<ChipBlueprintItem> CHIP_BLUEPRINT = ITEMS.register("chip_blueprint",
            () -> new ChipBlueprintItem(new Item.Properties().stacksTo(1)));
    public static final DeferredItem<ChipCaseItem> CHIP_CASE = ITEMS.register("chip_case",
            () -> new ChipCaseItem(new Item.Properties().stacksTo(1)));
    public static final DeferredItem<Item> TIER1_WASHER_PART = ITEMS.registerSimpleItem("tier1_washer_part");
    public static final DeferredItem<Item> TIER2_WASHER_PART = ITEMS.registerSimpleItem("tier2_washer_part");

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<CircuitBoardBlockEntity>> CIRCUIT_BOARD_BE =
            BLOCK_ENTITIES.register("circuit_board", () -> BlockEntityType.Builder
                    .of(CircuitBoardBlockEntity::new, CIRCUIT_BOARD.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<DissolverBlockEntity>> DISSOLVER_BE =
            BLOCK_ENTITIES.register("dissolver", () -> BlockEntityType.Builder
                    .of(DissolverBlockEntity::new, DISSOLVER.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<SolidifierBlockEntity>> SOLIDIFIER_BE =
            BLOCK_ENTITIES.register("solidifier", () -> BlockEntityType.Builder
                    .of(SolidifierBlockEntity::new, SOLIDIFIER.get()).build(null));

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> MAIN_TAB =
            CREATIVE_TABS.register("main", () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.chipfactory.main"))
                    .icon(() -> CIRCUIT_BOARD_ITEM.get().getDefaultInstance())
                    .displayItems((params, output) -> {
                        output.accept(CIRCUIT_BOARD_ITEM.get());
                        output.accept(DISSOLVER_ITEM.get());
                        output.accept(SOLIDIFIER_ITEM.get());
                        output.accept(HEATSINK_ITEM.get());
                        output.accept(CHIP_WRENCH.get());
                        output.accept(CHIP_BLUEPRINT.get());
                        output.accept(CHIP_CASE.get());
                        output.accept(TIER1_WASHER_PART.get());
                        output.accept(TIER2_WASHER_PART.get());
                    })
                    .build());

    public ChipFactoryNeoForge(IEventBus modEventBus) {
        ModBlocks.init(CIRCUIT_BOARD::get, DISSOLVER::get, SOLIDIFIER::get, HEATSINK::get);
        ModItems.init(CIRCUIT_BOARD_ITEM::get, DISSOLVER_ITEM::get, SOLIDIFIER_ITEM::get, HEATSINK_ITEM::get,
                CHIP_WRENCH::get, CHIP_BLUEPRINT::get, CHIP_CASE::get, TIER1_WASHER_PART::get, TIER2_WASHER_PART::get);
        ModBlockEntities.init(CIRCUIT_BOARD_BE::get, DISSOLVER_BE::get, SOLIDIFIER_BE::get);

        ChipFactoryPlatform.setBridge(new ChipFactoryPlatform.Bridge() {
            @Override public void sendToServer(CustomPacketPayload payload) { PacketDistributor.sendToServer(payload); }
            @Override public void sendToTrackingChunk(ServerLevel level, BlockPos pos, CustomPacketPayload payload) {
                PacketDistributor.sendToPlayersTrackingChunk(level, new ChunkPos(pos), payload);
            }
            @Override public boolean isOnSubLevel(Level level, BlockPos pos) {
                return SableCompanion.INSTANCE.getContaining(level, pos) != null;
            }
            @Override public Vec3 toWorldPos(Level level, BlockPos pos) {
                return SableCompanion.INSTANCE.projectOutOfSubLevel(level, Vec3.atCenterOf(pos));
            }
            @Override public double distanceToBlockSqr(Entity entity, Level level, BlockPos pos) {
                return SableCompanion.INSTANCE.distanceSquaredWithSubLevels(level, entity.position(), Vec3.atCenterOf(pos));
            }
        });

        BLOCKS.register(modEventBus);
        ITEMS.register(modEventBus);
        BLOCK_ENTITIES.register(modEventBus);
        CREATIVE_TABS.register(modEventBus);

        modEventBus.addListener(this::registerCapabilities);
        modEventBus.addListener(this::registerPayloads);
        NeoForge.EVENT_BUS.addListener((RegisterCommandsEvent e) -> DemoSetupCommand.register(e.getDispatcher()));
        NeoForge.EVENT_BUS.addListener((AddReloadListenerEvent e) -> e.addListener(new ChipFactoryRecipeReloadListener()));
    }

    private void registerPayloads(RegisterPayloadHandlersEvent event) {
        var r = event.registrar("1");
        r.playToServer(ModNetworking.BoardEditPayload.TYPE, ModNetworking.BoardEditPayload.STREAM_CODEC,
                (p, c) -> c.enqueueWork(() -> { if (c.player() instanceof ServerPlayer sp) ModNetworking.handleBoardEditOnServer(p, sp); }));
        r.playToServer(ModNetworking.BoardToggleBakePayload.TYPE, ModNetworking.BoardToggleBakePayload.STREAM_CODEC,
                (p, c) -> c.enqueueWork(() -> { if (c.player() instanceof ServerPlayer sp) ModNetworking.handleToggleBakeOnServer(p, sp); }));
        r.playToServer(ModNetworking.BoardConfigPayload.TYPE, ModNetworking.BoardConfigPayload.STREAM_CODEC,
                (p, c) -> c.enqueueWork(() -> { if (c.player() instanceof ServerPlayer sp) ModNetworking.handleBoardConfigOnServer(p, sp); }));
        r.playToServer(ModNetworking.BoardUndoPayload.TYPE, ModNetworking.BoardUndoPayload.STREAM_CODEC,
                (p, c) -> c.enqueueWork(() -> { if (c.player() instanceof ServerPlayer sp) ModNetworking.handleBoardUndoOnServer(p, sp); }));
        r.playToClient(ModNetworking.BoardAtomsDeltaPayload.TYPE, ModNetworking.BoardAtomsDeltaPayload.STREAM_CODEC,
                (p, c) -> c.enqueueWork(() -> ClientHooks.handleAtomsDelta(p)));
    }

    private void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, DISSOLVER_BE.get(), SidedInvWrapper::new);
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, SOLIDIFIER_BE.get(), SidedInvWrapper::new);
        event.registerBlockEntity(Capabilities.EnergyStorage.BLOCK, CIRCUIT_BOARD_BE.get(), (be, side) -> {
            CircuitBoardBlockEntity leader = be.resolveLeader();
            if (leader == null) return null;
            return new IEnergyStorage() {
                @Override public int receiveEnergy(int maxReceive, boolean simulate) { return leader.receiveEnergy(maxReceive, simulate); }
                @Override public int extractEnergy(int maxExtract, boolean simulate) { return 0; }
                @Override public int getEnergyStored() { return leader.getStoredEnergy(); }
                @Override public int getMaxEnergyStored() { return CircuitBoardBlockEntity.MAX_ENERGY; }
                @Override public boolean canExtract() { return false; }
                @Override public boolean canReceive() { return true; }
            };
        });
    }
}
