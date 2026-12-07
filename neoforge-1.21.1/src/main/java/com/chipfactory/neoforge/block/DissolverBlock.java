package com.chipfactory.neoforge.block;

import com.chipfactory.neoforge.blockentity.DissolverBlockEntity;
import com.chipfactory.neoforge.registry.ModBlockEntities;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.Nullable;

/**
 * Macro -> Micro Dissolver block.
 * Accepts tagged raw ores / blocks (via hoppers, pipes, or right-clicking with an item)
 * and breaks them down into 256 raw atoms pushed into an adjacent Circuit Board.
 */
public final class DissolverBlock extends BaseEntityBlock {

    public static final MapCodec<DissolverBlock> CODEC = simpleCodec(DissolverBlock::new);

    public DissolverBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    protected ItemInteractionResult useItemOn(
            ItemStack stack, BlockState state, Level level, BlockPos pos,
            Player player, InteractionHand hand, BlockHitResult hitResult
    ) {
        if (stack.isEmpty()) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (level.getBlockEntity(pos) instanceof DissolverBlockEntity dissolver) {
            if (!level.isClientSide()) {
                ItemStack remainder = dissolver.itemHandler().insertItem(0, stack.copy(), false);
                if (remainder.getCount() != stack.getCount()) {
                    if (!player.getAbilities().instabuild) {
                        player.setItemInHand(hand, remainder);
                    }
                    return ItemInteractionResult.CONSUME;
                }
            }
            return ItemInteractionResult.SUCCESS;
        }
        return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new DissolverBlockEntity(pos, state);
    }

    @Override
    public @Nullable <T extends BlockEntity> BlockEntityTicker<T> getTicker(
            Level level, BlockState state, BlockEntityType<T> type
    ) {
        if (level.isClientSide()) {
            return null;
        }
        return createTickerHelper(type, ModBlockEntities.DISSOLVER.get(), DissolverBlockEntity::serverTick);
    }
}
