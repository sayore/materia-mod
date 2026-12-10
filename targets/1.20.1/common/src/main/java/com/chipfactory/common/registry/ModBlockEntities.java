package com.chipfactory.common.registry;

import com.chipfactory.common.blockentity.CircuitBoardBlockEntity;
import com.chipfactory.common.blockentity.DissolverBlockEntity;
import com.chipfactory.common.blockentity.SolidifierBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;

import java.util.function.Supplier;

public final class ModBlockEntities {
    public static Supplier<BlockEntityType<CircuitBoardBlockEntity>> CIRCUIT_BOARD;
    public static Supplier<BlockEntityType<DissolverBlockEntity>> DISSOLVER;
    public static Supplier<BlockEntityType<SolidifierBlockEntity>> SOLIDIFIER;

    private ModBlockEntities() {}

    public static void init(
            Supplier<BlockEntityType<CircuitBoardBlockEntity>> circuitBoard,
            Supplier<BlockEntityType<DissolverBlockEntity>> dissolver,
            Supplier<BlockEntityType<SolidifierBlockEntity>> solidifier
    ) {
        CIRCUIT_BOARD = circuitBoard;
        DISSOLVER = dissolver;
        SOLIDIFIER = solidifier;
    }
}
