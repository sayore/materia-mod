package com.chipfactory.common.platform;

import com.chipfactory.common.network.ModNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public final class ChipFactoryPlatform {
    public interface Bridge {
        void sendToServer(Object payload);
        void sendToTrackingChunk(ServerLevel level, BlockPos pos, ModNetworking.BoardAtomsDeltaPayload payload);
        default boolean isOnSubLevel(Level level, BlockPos pos) { return false; }
        default Vec3 toWorldPos(Level level, BlockPos pos) { return Vec3.atCenterOf(pos); }
        default double distanceToBlockSqr(Entity entity, Level level, BlockPos pos) {
            return entity.position().distanceToSqr(Vec3.atCenterOf(pos));
        }
    }

    private static Bridge bridge;

    private ChipFactoryPlatform() {}

    public static void setBridge(Bridge b) {
        bridge = b;
    }

    public static void sendToServer(Object payload) {
        if (bridge != null) bridge.sendToServer(payload);
    }

    public static void sendToTrackingChunk(ServerLevel level, BlockPos pos, ModNetworking.BoardAtomsDeltaPayload payload) {
        if (bridge != null) bridge.sendToTrackingChunk(level, pos, payload);
    }

    public static boolean isOnSubLevel(Level level, BlockPos pos) {
        return bridge != null && bridge.isOnSubLevel(level, pos);
    }

    public static Vec3 toWorldPos(Level level, BlockPos pos) {
        return bridge != null ? bridge.toWorldPos(level, pos) : Vec3.atCenterOf(pos);
    }

    public static double distanceToBlockSqr(Entity entity, Level level, BlockPos pos) {
        return bridge != null ? bridge.distanceToBlockSqr(entity, level, pos)
                : entity.position().distanceToSqr(Vec3.atCenterOf(pos));
    }
}
