package com.chipfactory.neoforge.registry;

import com.chipfactory.neoforge.ChipFactoryMod;
import com.chipfactory.neoforge.block.CircuitBoardBlock;
import com.chipfactory.neoforge.block.DissolverBlock;
import com.chipfactory.neoforge.block.HeatsinkBlock;
import com.chipfactory.neoforge.block.SolidifierBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModBlocks {

    private ModBlocks() {}

    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(ChipFactoryMod.MOD_ID);

    public static final DeferredBlock<CircuitBoardBlock> CIRCUIT_BOARD = BLOCKS.register(
            "circuit_board",
            () -> new CircuitBoardBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_GREEN)
                    .strength(2.0f, 6.0f)
                    .sound(SoundType.METAL)
                    .noOcclusion())
    );

    public static final DeferredBlock<DissolverBlock> DISSOLVER = BLOCKS.register(
            "dissolver",
            () -> new DissolverBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .strength(3.0f, 6.0f)
                    .sound(SoundType.METAL))
    );

    public static final DeferredBlock<SolidifierBlock> SOLIDIFIER = BLOCKS.register(
            "solidifier",
            () -> new SolidifierBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .strength(3.0f, 6.0f)
                    .sound(SoundType.METAL))
    );

    public static final DeferredBlock<HeatsinkBlock> HEATSINK = BLOCKS.register(
            "heatsink",
            () -> new HeatsinkBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_ORANGE)
                    .strength(2.5f, 6.0f)
                    .sound(SoundType.COPPER))
    );
}
