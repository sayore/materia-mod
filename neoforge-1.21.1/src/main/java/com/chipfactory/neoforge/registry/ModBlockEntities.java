package com.chipfactory.neoforge.registry;

import com.chipfactory.neoforge.ChipFactoryMod;
import com.chipfactory.neoforge.blockentity.CircuitBoardBlockEntity;
import com.chipfactory.neoforge.blockentity.DissolverBlockEntity;
import com.chipfactory.neoforge.blockentity.SolidifierBlockEntity;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModBlockEntities {

    private ModBlockEntities() {}

    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, ChipFactoryMod.MOD_ID);

    @SuppressWarnings("DataFlowIssue")
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<CircuitBoardBlockEntity>> CIRCUIT_BOARD =
            BLOCK_ENTITIES.register("circuit_board", () -> BlockEntityType.Builder
                    .of(CircuitBoardBlockEntity::new, ModBlocks.CIRCUIT_BOARD.get())
                    .build(null));

    @SuppressWarnings("DataFlowIssue")
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<DissolverBlockEntity>> DISSOLVER =
            BLOCK_ENTITIES.register("dissolver", () -> BlockEntityType.Builder
                    .of(DissolverBlockEntity::new, ModBlocks.DISSOLVER.get())
                    .build(null));

    @SuppressWarnings("DataFlowIssue")
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<SolidifierBlockEntity>> SOLIDIFIER =
            BLOCK_ENTITIES.register("solidifier", () -> BlockEntityType.Builder
                    .of(SolidifierBlockEntity::new, ModBlocks.SOLIDIFIER.get())
                    .build(null));
}
