package com.chipfactory.common.network;

import com.chipfactory.common.ChipFactoryMod;
import com.chipfactory.common.blockentity.CircuitBoardBlockEntity;
import com.chipfactory.common.compat.SableCompat;
import com.chipfactory.core.board.Direction2D;
import com.chipfactory.core.board.MicroPos;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.List;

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

    public record BoardEditPayload(BlockPos leaderPos, int microX, int microZ, int toolOrdinal, int facingOrdinal) {
        public static final ResourceLocation ID = new ResourceLocation(ChipFactoryMod.MOD_ID, "board_edit");

        public void encode(FriendlyByteBuf buf) {
            buf.writeBlockPos(leaderPos);
            buf.writeVarInt(microX);
            buf.writeVarInt(microZ);
            buf.writeVarInt(toolOrdinal);
            buf.writeVarInt(facingOrdinal);
        }

        public static BoardEditPayload decode(FriendlyByteBuf buf) {
            return new BoardEditPayload(buf.readBlockPos(), buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), buf.readVarInt());
        }
    }

    public record BoardToggleBakePayload(BlockPos leaderPos) {
        public static final ResourceLocation ID = new ResourceLocation(ChipFactoryMod.MOD_ID, "board_toggle_bake");

        public void encode(FriendlyByteBuf buf) { buf.writeBlockPos(leaderPos); }
        public static BoardToggleBakePayload decode(FriendlyByteBuf buf) { return new BoardToggleBakePayload(buf.readBlockPos()); }
    }

    public record BoardConfigPayload(BlockPos leaderPos, int microX, int microZ) {
        public static final ResourceLocation ID = new ResourceLocation(ChipFactoryMod.MOD_ID, "board_config");

        public void encode(FriendlyByteBuf buf) {
            buf.writeBlockPos(leaderPos);
            buf.writeVarInt(microX);
            buf.writeVarInt(microZ);
        }

        public static BoardConfigPayload decode(FriendlyByteBuf buf) {
            return new BoardConfigPayload(buf.readBlockPos(), buf.readVarInt(), buf.readVarInt());
        }
    }

    public record BoardUndoPayload(BlockPos leaderPos) {
        public static final ResourceLocation ID = new ResourceLocation(ChipFactoryMod.MOD_ID, "board_undo");

        public void encode(FriendlyByteBuf buf) { buf.writeBlockPos(leaderPos); }
        public static BoardUndoPayload decode(FriendlyByteBuf buf) { return new BoardUndoPayload(buf.readBlockPos()); }
    }

    public record AtomDeltaEntry(int x, int z, String atomId) {}

    public record BoardAtomsDeltaPayload(BlockPos leaderPos, List<AtomDeltaEntry> entries) {
        public static final ResourceLocation ID = new ResourceLocation(ChipFactoryMod.MOD_ID, "board_atoms_delta");

        public void encode(FriendlyByteBuf buf) {
            buf.writeBlockPos(leaderPos);
            buf.writeVarInt(entries.size());
            for (AtomDeltaEntry e : entries) {
                buf.writeVarInt(e.x());
                buf.writeVarInt(e.z());
                buf.writeUtf(e.atomId());
            }
        }

        public static BoardAtomsDeltaPayload decode(FriendlyByteBuf buf) {
            BlockPos pos = buf.readBlockPos();
            int n = Math.min(4096, buf.readVarInt());
            List<AtomDeltaEntry> list = new ArrayList<>(n);
            for (int i = 0; i < n; i++) {
                list.add(new AtomDeltaEntry(buf.readVarInt(), buf.readVarInt(), buf.readUtf()));
            }
            return new BoardAtomsDeltaPayload(pos, list);
        }
    }

    public static void handleBoardEditOnServer(BoardEditPayload payload, ServerPlayer player) {
        if (player == null) return;
        var level = player.serverLevel();
        if (SableCompat.distanceToBlockSqr(player, level, payload.leaderPos()) > 16.0 * 16.0) return;
        if (!(level.getBlockEntity(payload.leaderPos()) instanceof CircuitBoardBlockEntity be)) return;
        CircuitBoardBlockEntity leader = be.resolveLeader();
        if (leader == null) return;
        EditTool[] tools = EditTool.values();
        Direction2D[] dirs = Direction2D.values();
        if (payload.toolOrdinal() < 0 || payload.toolOrdinal() >= tools.length
                || payload.facingOrdinal() < 0 || payload.facingOrdinal() >= dirs.length) return;
        leader.applyEditorEdit(player, new MicroPos(payload.microX(), payload.microZ()),
                tools[payload.toolOrdinal()], dirs[payload.facingOrdinal()]);
    }

    public static void handleToggleBakeOnServer(BoardToggleBakePayload payload, ServerPlayer player) {
        if (player == null) return;
        var level = player.serverLevel();
        if (SableCompat.distanceToBlockSqr(player, level, payload.leaderPos()) > 16.0 * 16.0) return;
        if (level.getBlockEntity(payload.leaderPos()) instanceof CircuitBoardBlockEntity be) {
            CircuitBoardBlockEntity leader = be.resolveLeader();
            if (leader != null) leader.toggleBake();
        }
    }

    public static void handleBoardConfigOnServer(BoardConfigPayload payload, ServerPlayer player) {
        if (player == null) return;
        var level = player.serverLevel();
        if (SableCompat.distanceToBlockSqr(player, level, payload.leaderPos()) > 16.0 * 16.0) return;
        if (level.getBlockEntity(payload.leaderPos()) instanceof CircuitBoardBlockEntity be) {
            var leader = be.resolveLeader();
            if (leader != null) leader.cycleConfigAt(new MicroPos(payload.microX(), payload.microZ()));
        }
    }

    public static void handleBoardUndoOnServer(BoardUndoPayload payload, ServerPlayer player) {
        if (player == null) return;
        var level = player.serverLevel();
        if (SableCompat.distanceToBlockSqr(player, level, payload.leaderPos()) > 16.0 * 16.0) return;
        if (level.getBlockEntity(payload.leaderPos()) instanceof CircuitBoardBlockEntity be) {
            var leader = be.resolveLeader();
            if (leader != null) leader.undoLastEdit();
        }
    }
}
