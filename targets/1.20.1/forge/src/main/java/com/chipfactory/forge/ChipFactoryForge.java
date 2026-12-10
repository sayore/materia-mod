package com.chipfactory.forge;

import com.chipfactory.common.ChipFactoryMod;
import com.chipfactory.common.block.CircuitBoardBlock;
import com.chipfactory.common.block.DissolverBlock;
import com.chipfactory.common.block.HeatsinkBlock;
import com.chipfactory.common.block.SolidifierBlock;
import com.chipfactory.common.blockentity.CircuitBoardBlockEntity;
import com.chipfactory.common.blockentity.DissolverBlockEntity;
import com.chipfactory.common.blockentity.SolidifierBlockEntity;
import com.chipfactory.common.client.CircuitBoardRenderer;
import com.chipfactory.common.client.CircuitBoardScreen;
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
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.capabilities.ICapabilityProvider;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.energy.IEnergyStorage;
import net.minecraftforge.event.AddReloadListenerEvent;
import net.minecraftforge.event.AttachCapabilitiesEvent;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.items.wrapper.SidedInvWrapper;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Optional;

@Mod(ChipFactoryMod.MOD_ID)
public final class ChipFactoryForge {
    private static final String PROTOCOL_VERSION = "1";
    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(ChipFactoryMod.MOD_ID, "main"),
            () -> PROTOCOL_VERSION,
            PROTOCOL_VERSION::equals,
            PROTOCOL_VERSION::equals
    );

    public static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, ChipFactoryMod.MOD_ID);
    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, ChipFactoryMod.MOD_ID);
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, ChipFactoryMod.MOD_ID);
    public static final DeferredRegister<CreativeModeTab> CREATIVE_TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, ChipFactoryMod.MOD_ID);

    public static final RegistryObject<CircuitBoardBlock> CIRCUIT_BOARD = BLOCKS.register("circuit_board",
            () -> new CircuitBoardBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_GREEN).strength(2.5F, 6.0F).sound(SoundType.METAL).noOcclusion()));
    public static final RegistryObject<DissolverBlock> DISSOLVER = BLOCKS.register("dissolver",
            () -> new DissolverBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL).strength(3.0F, 6.0F).sound(SoundType.METAL)));
    public static final RegistryObject<SolidifierBlock> SOLIDIFIER = BLOCKS.register("solidifier",
            () -> new SolidifierBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL).strength(3.0F, 6.0F).sound(SoundType.METAL)));
    public static final RegistryObject<HeatsinkBlock> HEATSINK = BLOCKS.register("heatsink",
            () -> new HeatsinkBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_LIGHT_GRAY).strength(2.0F, 4.0F).sound(SoundType.METAL)));

    public static final RegistryObject<BlockItem> CIRCUIT_BOARD_ITEM = ITEMS.register("circuit_board",
            () -> new BlockItem(CIRCUIT_BOARD.get(), new Item.Properties()));
    public static final RegistryObject<BlockItem> DISSOLVER_ITEM = ITEMS.register("dissolver",
            () -> new BlockItem(DISSOLVER.get(), new Item.Properties()));
    public static final RegistryObject<BlockItem> SOLIDIFIER_ITEM = ITEMS.register("solidifier",
            () -> new BlockItem(SOLIDIFIER.get(), new Item.Properties()));
    public static final RegistryObject<BlockItem> HEATSINK_ITEM = ITEMS.register("heatsink",
            () -> new BlockItem(HEATSINK.get(), new Item.Properties()));
    public static final RegistryObject<ChipWrenchItem> CHIP_WRENCH = ITEMS.register("chip_wrench",
            () -> new ChipWrenchItem(new Item.Properties().stacksTo(1)));
    public static final RegistryObject<ChipBlueprintItem> CHIP_BLUEPRINT = ITEMS.register("chip_blueprint",
            () -> new ChipBlueprintItem(new Item.Properties().stacksTo(1)));
    public static final RegistryObject<ChipCaseItem> CHIP_CASE = ITEMS.register("chip_case",
            () -> new ChipCaseItem(new Item.Properties().stacksTo(1)));
    public static final RegistryObject<Item> TIER1_WASHER_PART = ITEMS.register("tier1_washer_part",
            () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> TIER2_WASHER_PART = ITEMS.register("tier2_washer_part",
            () -> new Item(new Item.Properties()));

    public static final RegistryObject<BlockEntityType<CircuitBoardBlockEntity>> CIRCUIT_BOARD_BE =
            BLOCK_ENTITIES.register("circuit_board", () -> BlockEntityType.Builder
                    .of(CircuitBoardBlockEntity::new, CIRCUIT_BOARD.get()).build(null));
    public static final RegistryObject<BlockEntityType<DissolverBlockEntity>> DISSOLVER_BE =
            BLOCK_ENTITIES.register("dissolver", () -> BlockEntityType.Builder
                    .of(DissolverBlockEntity::new, DISSOLVER.get()).build(null));
    public static final RegistryObject<BlockEntityType<SolidifierBlockEntity>> SOLIDIFIER_BE =
            BLOCK_ENTITIES.register("solidifier", () -> BlockEntityType.Builder
                    .of(SolidifierBlockEntity::new, SOLIDIFIER.get()).build(null));

    public static final RegistryObject<CreativeModeTab> MAIN_TAB = CREATIVE_TABS.register("main",
            () -> CreativeModeTab.builder()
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

    public ChipFactoryForge() {
        IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        BLOCK_ENTITIES.register(modBus);
        CREATIVE_TABS.register(modBus);

        ModBlocks.init(CIRCUIT_BOARD::get, DISSOLVER::get, SOLIDIFIER::get, HEATSINK::get);
        ModItems.init(CIRCUIT_BOARD_ITEM::get, DISSOLVER_ITEM::get, SOLIDIFIER_ITEM::get, HEATSINK_ITEM::get,
                CHIP_WRENCH::get, CHIP_BLUEPRINT::get, CHIP_CASE::get, TIER1_WASHER_PART::get, TIER2_WASHER_PART::get);
        ModBlockEntities.init(CIRCUIT_BOARD_BE::get, DISSOLVER_BE::get, SOLIDIFIER_BE::get);

        int id = 0;
        CHANNEL.registerMessage(id++, ModNetworking.BoardEditPayload.class, ModNetworking.BoardEditPayload::encode,
                ModNetworking.BoardEditPayload::decode, (m, c) -> {
                    var ctx = c.get();
                    ctx.enqueueWork(() -> { ServerPlayer sp = ctx.getSender(); if (sp != null) ModNetworking.handleBoardEditOnServer(m, sp); });
                    ctx.setPacketHandled(true);
                }, Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(id++, ModNetworking.BoardToggleBakePayload.class, ModNetworking.BoardToggleBakePayload::encode,
                ModNetworking.BoardToggleBakePayload::decode, (m, c) -> {
                    var ctx = c.get();
                    ctx.enqueueWork(() -> { ServerPlayer sp = ctx.getSender(); if (sp != null) ModNetworking.handleToggleBakeOnServer(m, sp); });
                    ctx.setPacketHandled(true);
                }, Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(id++, ModNetworking.BoardConfigPayload.class, ModNetworking.BoardConfigPayload::encode,
                ModNetworking.BoardConfigPayload::decode, (m, c) -> {
                    var ctx = c.get();
                    ctx.enqueueWork(() -> { ServerPlayer sp = ctx.getSender(); if (sp != null) ModNetworking.handleBoardConfigOnServer(m, sp); });
                    ctx.setPacketHandled(true);
                }, Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(id++, ModNetworking.BoardUndoPayload.class, ModNetworking.BoardUndoPayload::encode,
                ModNetworking.BoardUndoPayload::decode, (m, c) -> {
                    var ctx = c.get();
                    ctx.enqueueWork(() -> { ServerPlayer sp = ctx.getSender(); if (sp != null) ModNetworking.handleBoardUndoOnServer(m, sp); });
                    ctx.setPacketHandled(true);
                }, Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(id++, ModNetworking.BoardAtomsDeltaPayload.class, ModNetworking.BoardAtomsDeltaPayload::encode,
                ModNetworking.BoardAtomsDeltaPayload::decode, (m, c) -> {
                    var ctx = c.get();
                    ctx.enqueueWork(() -> ClientHooks.handleAtomsDelta(m));
                    ctx.setPacketHandled(true);
                }, Optional.of(NetworkDirection.PLAY_TO_CLIENT));

        ChipFactoryPlatform.setBridge(new ChipFactoryPlatform.Bridge() {
            @Override public void sendToServer(Object payload) { CHANNEL.sendToServer(payload); }
            @Override public void sendToTrackingChunk(ServerLevel level, BlockPos pos, ModNetworking.BoardAtomsDeltaPayload payload) {
                CHANNEL.send(PacketDistributor.TRACKING_CHUNK.with(() -> level.getChunkAt(pos)), payload);
            }
        });

        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> {
            ClientHooks.initClient(
                    pos -> Minecraft.getInstance().setScreen(new CircuitBoardScreen(pos)),
                    payload -> {
                        var level = Minecraft.getInstance().level;
                        if (level != null && level.getBlockEntity(payload.leaderPos()) instanceof CircuitBoardBlockEntity be) {
                            be.applyClientAtomsDelta(payload.entries());
                        }
                    }
            );
            modBus.addListener((EntityRenderersEvent.RegisterRenderers e) ->
                    e.registerBlockEntityRenderer(ModBlockEntities.CIRCUIT_BOARD.get(), CircuitBoardRenderer::new));
        });

        MinecraftForge.EVENT_BUS.addListener((RegisterCommandsEvent e) -> DemoSetupCommand.register(e.getDispatcher()));
        MinecraftForge.EVENT_BUS.addListener((AddReloadListenerEvent e) -> e.addListener(new ChipFactoryRecipeReloadListener()));
        MinecraftForge.EVENT_BUS.addGenericListener(BlockEntity.class, this::attachBlockEntityCapabilities);
    }

    private void attachBlockEntityCapabilities(AttachCapabilitiesEvent<BlockEntity> event) {
        BlockEntity be = event.getObject();
        if (be instanceof DissolverBlockEntity d) {
            event.addCapability(new ResourceLocation(ChipFactoryMod.MOD_ID, "item_handler"), new ICapabilityProvider() {
                @Override
                public <T> @NotNull LazyOptional<T> getCapability(@NotNull Capability<T> cap, @Nullable Direction side) {
                    return cap == ForgeCapabilities.ITEM_HANDLER ? LazyOptional.of(() -> new SidedInvWrapper(d, side)).cast() : LazyOptional.empty();
                }
            });
        } else if (be instanceof SolidifierBlockEntity s) {
            event.addCapability(new ResourceLocation(ChipFactoryMod.MOD_ID, "item_handler"), new ICapabilityProvider() {
                @Override
                public <T> @NotNull LazyOptional<T> getCapability(@NotNull Capability<T> cap, @Nullable Direction side) {
                    return cap == ForgeCapabilities.ITEM_HANDLER ? LazyOptional.of(() -> new SidedInvWrapper(s, side)).cast() : LazyOptional.empty();
                }
            });
        } else if (be instanceof CircuitBoardBlockEntity cb) {
            event.addCapability(new ResourceLocation(ChipFactoryMod.MOD_ID, "energy"), new ICapabilityProvider() {
                @Override
                public <T> @NotNull LazyOptional<T> getCapability(@NotNull Capability<T> cap, @Nullable Direction side) {
                    if (cap != ForgeCapabilities.ENERGY) return LazyOptional.empty();
                    CircuitBoardBlockEntity leader = cb.resolveLeader();
                    if (leader == null) return LazyOptional.empty();
                    IEnergyStorage storage = new IEnergyStorage() {
                        @Override public int receiveEnergy(int maxReceive, boolean simulate) { return leader.receiveEnergy(maxReceive, simulate); }
                        @Override public int extractEnergy(int maxExtract, boolean simulate) { return 0; }
                        @Override public int getEnergyStored() { return leader.getStoredEnergy(); }
                        @Override public int getMaxEnergyStored() { return CircuitBoardBlockEntity.MAX_ENERGY; }
                        @Override public boolean canExtract() { return false; }
                        @Override public boolean canReceive() { return true; }
                    };
                    return LazyOptional.of(() -> storage).cast();
                }
            });
        }
    }
}
