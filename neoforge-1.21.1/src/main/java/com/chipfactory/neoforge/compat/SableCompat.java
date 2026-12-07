package com.chipfactory.neoforge.compat;

import dev.ryanhcode.sable.companion.SableCompanion;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Sable / Create: Aeronautics compatibility layer powered by {@code sable-companion}.
 *
 * <p>When Sable is not installed, {@code sable-companion} provides zero-overhead default stubs.
 * When a CircuitBoard is assembled onto a moving airship / Sub-Level, these helpers project
 * local Sub-Level coordinates back to world space so interaction distance checks remain accurate.
 */
public final class SableCompat {

    private SableCompat() {}

    public static boolean isOnSubLevel(Level level, BlockPos pos) {
        return SableCompanion.INSTANCE.getContaining(level, pos) != null;
    }

    public static Vec3 toWorldPos(Level level, BlockPos pos) {
        Vec3 center = Vec3.atCenterOf(pos);
        return SableCompanion.INSTANCE.projectOutOfSubLevel(level, center);
    }

    public static double distanceToBlockSqr(Entity entity, Level level, BlockPos pos) {
        return SableCompanion.INSTANCE.distanceSquaredWithSubLevels(level, entity.position(), Vec3.atCenterOf(pos));
    }
}
