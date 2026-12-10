package com.chipfactory.common.registry;

import com.chipfactory.common.block.CircuitBoardBlock;
import com.chipfactory.common.block.DissolverBlock;
import com.chipfactory.common.block.HeatsinkBlock;
import com.chipfactory.common.block.SolidifierBlock;

import java.util.function.Supplier;

public final class ModBlocks {
    public static Supplier<CircuitBoardBlock> CIRCUIT_BOARD;
    public static Supplier<DissolverBlock> DISSOLVER;
    public static Supplier<SolidifierBlock> SOLIDIFIER;
    public static Supplier<HeatsinkBlock> HEATSINK;

    private ModBlocks() {}

    public static void init(
            Supplier<CircuitBoardBlock> circuitBoard,
            Supplier<DissolverBlock> dissolver,
            Supplier<SolidifierBlock> solidifier,
            Supplier<HeatsinkBlock> heatsink
    ) {
        CIRCUIT_BOARD = circuitBoard;
        DISSOLVER = dissolver;
        SOLIDIFIER = solidifier;
        HEATSINK = heatsink;
    }
}
