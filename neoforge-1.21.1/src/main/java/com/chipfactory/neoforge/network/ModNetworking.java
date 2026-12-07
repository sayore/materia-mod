package com.chipfactory.neoforge.network;

import com.chipfactory.core.board.Direction2D;
import com.chipfactory.core.board.MicroPos;
import com.chipfactory.neoforge.ChipFactoryMod;
import com.chipfactory.neoforge.blockentity.CircuitBoardBlockEntity;
import com.chipfactory.neoforge.compat.SableCompat;
import io.netty.buffer.ByteBuf;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

import java.util.List;

/**
 * NeoForge 1.21.1 networking payloads for interactive Board Editor edits, Bake/Unbake toggles,
 * and lightweight Server -> Client atom delta synchronization.
 */
public final class ModNetworking {

    private ModNetworking() {}

    public enum EditTool {
        ERASE,
        BELT,
        BELT_T2,
        BELT_T3,
        UNDERGROUND_IN,
        UNDERGROUND_OUT,
        SPLITTER,
        WASHER_LV0,
        WASHER_LV1,
        WASHER_LV2,
        SIFTER,
        OVEN,
        FABRICATOR,
        TRASH,
        INPUT_PORT,
        OUTPUT_PORT,
        POWER_SOURCE,
        POWER_SOURCE_5V,
        POWER_SOURCE_24V,
        POWER_TRACE,
        RESISTOR,
        RESISTOR_1,
        RESISTOR_5,
        RESISTOR_10
    }

    public record AtomDeltaEntry(int x, int z, String atomId) {
        public static final StreamCodec<ByteBuf, AtomDeltaEntry> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, AtomDeltaEntry::x,
                ByteBufCodecs.VAR_INT, AtomDeltaEntry::z,
                ByteBufCodecs.STRING_UTF8, AtomDeltaEntry::atomId,
                AtomDeltaEntry::new
        );
    }

    public record BoardAtomsDeltaPayload(BlockPos leaderPos, List<AtomDeltaEntry> entries)
            implements CustomPacketPayload {

        public static final Type<BoardAtomsDeltaPayload> TYPE =
                new Type<>(ResourceLocation.fromNamespaceAndPath(ChipFactoryMod.MOD_ID, "board_atoms_delta"));

        public static final StreamCodec<ByteBuf, BoardAtomsDeltaPayload> STREAM_CODEC = StreamCodec.composite(
                BlockPos.STREAM_CODEC, BoardAtomsDeltaPayload::leaderPos,
                AtomDeltaEntry.STREAM_CODEC.apply(ByteBufCodecs.list()), BoardAtomsDeltaPayload::entries,
                BoardAtomsDeltaPayload::new
        );

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public record BoardEditPayload(BlockPos leaderPos, int microX, int microZ, int toolOrdinal, int facingOrdinal)
            implements CustomPacketPayload {

        public static final Type<BoardEditPayload> TYPE =
                new Type<>(ResourceLocation.fromNamespaceAndPath(ChipFactoryMod.MOD_ID, "board_edit"));

        public static final StreamCodec<ByteBuf, BoardEditPayload> STREAM_CODEC = StreamCodec.composite(
                BlockPos.STREAM_CODEC, BoardEditPayload::leaderPos,
                ByteBufCodecs.VAR_INT, BoardEditPayload::microX,
                ByteBufCodecs.VAR_INT, BoardEditPayload::microZ,
                ByteBufCodecs.VAR_INT, BoardEditPayload::toolOrdinal,
                ByteBufCodecs.VAR_INT, BoardEditPayload::facingOrdinal,
                BoardEditPayload::new
        );

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public record BoardToggleBakePayload(BlockPos leaderPos) implements CustomPacketPayload {

        public static final Type<BoardToggleBakePayload> TYPE =
                new Type<>(ResourceLocation.fromNamespaceAndPath(ChipFactoryMod.MOD_ID, "board_toggle_bake"));

        public static final StreamCodec<ByteBuf, BoardToggleBakePayload> STREAM_CODEC = StreamCodec.composite(
                BlockPos.STREAM_CODEC, BoardToggleBakePayload::leaderPos,
                BoardToggleBakePayload::new
        );

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public record BoardConfigPayload(BlockPos leaderPos, int microX, int microZ) implements CustomPacketPayload {

        public static final Type<BoardConfigPayload> TYPE =
                new Type<>(ResourceLocation.fromNamespaceAndPath(ChipFactoryMod.MOD_ID, "board_config"));

        public static final StreamCodec<ByteBuf, BoardConfigPayload> STREAM_CODEC = StreamCodec.composite(
                BlockPos.STREAM_CODEC, BoardConfigPayload::leaderPos,
                ByteBufCodecs.VAR_INT, BoardConfigPayload::microX,
                ByteBufCodecs.VAR_INT, BoardConfigPayload::microZ,
                BoardConfigPayload::new
        );

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public record BoardUndoPayload(BlockPos leaderPos) implements CustomPacketPayload {

        public static final Type<BoardUndoPayload> TYPE =
                new Type<>(ResourceLocation.fromNamespaceAndPath(ChipFactoryMod.MOD_ID, "board_undo"));

        public static final StreamCodec<ByteBuf, BoardUndoPayload> STREAM_CODEC = StreamCodec.composite(
                BlockPos.STREAM_CODEC, BoardUndoPayload::leaderPos,
                BoardUndoPayload::new
        );

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public static void registerPayloads(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar("1");
        registrar.playToServer(BoardEditPayload.TYPE, BoardEditPayload.STREAM_CODEC, ModNetworking::handleBoardEdit);
        registrar.playToServer(BoardToggleBakePayload.TYPE, BoardToggleBakePayload.STREAM_CODEC, ModNetworking::handleToggleBake);
        registrar.playToServer(BoardConfigPayload.TYPE, BoardConfigPayload.STREAM_CODEC, ModNetworking::handleBoardConfig);
        registrar.playToServer(BoardUndoPayload.TYPE, BoardUndoPayload.STREAM_CODEC, ModNetworking::handleBoardUndo);
        registrar.playToClient(BoardAtomsDeltaPayload.TYPE, BoardAtomsDeltaPayload.STREAM_CODEC, ModNetworking::handleAtomsDelta);
    }

    private static void handleBoardEdit(BoardEditPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) {
                return;
            }
            var level = player.serverLevel();
            if (SableCompat.distanceToBlockSqr(player, level, payload.leaderPos()) > 16.0 * 16.0) {
                return;
            }
            if (!(level.getBlockEntity(payload.leaderPos()) instanceof CircuitBoardBlockEntity be)) {
                return;
            }
            CircuitBoardBlockEntity leader = be.resolveLeader();
            if (leader == null) {
                return;
            }
            EditTool[] tools = EditTool.values();
            Direction2D[] dirs = Direction2D.values();
            if (payload.toolOrdinal() < 0 || payload.toolOrdinal() >= tools.length
                    || payload.facingOrdinal() < 0 || payload.facingOrdinal() >= dirs.length) {
                return;
            }
            leader.applyEditorEdit(
                    player,
                    new MicroPos(payload.microX(), payload.microZ()),
                    tools[payload.toolOrdinal()],
                    dirs[payload.facingOrdinal()]
            );
        });
    }

    private static void handleToggleBake(BoardToggleBakePayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) {
                return;
            }
            var level = player.serverLevel();
            if (SableCompat.distanceToBlockSqr(player, level, payload.leaderPos()) > 16.0 * 16.0) {
                return;
            }
            if (level.getBlockEntity(payload.leaderPos()) instanceof CircuitBoardBlockEntity be) {
                CircuitBoardBlockEntity leader = be.resolveLeader();
                if (leader != null) {
                    leader.toggleBake();
                }
            }
        });
    }

    private static void handleBoardConfig(BoardConfigPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) return;
            var level = player.serverLevel();
            if (SableCompat.distanceToBlockSqr(player, level, payload.leaderPos()) > 16.0 * 16.0) return;
            if (level.getBlockEntity(payload.leaderPos()) instanceof CircuitBoardBlockEntity be) {
                var leader = be.resolveLeader();
                if (leader != null) {
                    leader.cycleConfigAt(new MicroPos(payload.microX(), payload.microZ()));
                }
            }
        });
    }

    private static void handleBoardUndo(BoardUndoPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) return;
            var level = player.serverLevel();
            if (SableCompat.distanceToBlockSqr(player, level, payload.leaderPos()) > 16.0 * 16.0) return;
            if (level.getBlockEntity(payload.leaderPos()) instanceof CircuitBoardBlockEntity be) {
                var leader = be.resolveLeader();
                if (leader != null) {
                    leader.undoLastEdit();
                }
            }
        });
    }

    private static void handleAtomsDelta(BoardAtomsDeltaPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            var level = Minecraft.getInstance().level;
            if (level == null) {
                return;
            }
            if (level.getBlockEntity(payload.leaderPos()) instanceof CircuitBoardBlockEntity be) {
                be.applyClientAtomsDelta(payload.entries());
            }
        });
    }
}
