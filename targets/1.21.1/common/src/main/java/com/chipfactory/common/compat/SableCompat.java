package com.chipfactory.common.compat;

import com.chipfactory.common.platform.ChipFactoryPlatform;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public final class SableCompat {
    private SableCompat() {}

    public static boolean isOnSubLevel(Level level, BlockPos pos) {
        return ChipFactoryPlatform.isOnSubLevel(level, pos);
    }

    public static Vec3 toWorldPos(Level level, BlockPos pos) {
        return ChipFactoryPlatform.toWorldPos(level, pos);
    }

    public static double distanceToBlockSqr(Entity entity, Level level, BlockPos pos) {
        return ChipFactoryPlatform.distanceToBlockSqr(entity, level, pos);
    }
}
