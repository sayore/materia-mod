package com.chipfactory.neoforge.item;

import com.chipfactory.neoforge.blockentity.CircuitBoardBlockEntity;
import com.chipfactory.neoforge.board.BoardNbtCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;

/**
 * Chip Blueprint schematic item.
 * <ul>
 *     <li>Shift + Right-click on a Circuit Board: Copies its layout and footprint onto this blueprint.</li>
 *     <li>Right-click on another Circuit Board with a matching footprint: Stamps the saved layout onto it!</li>
 * </ul>
 */
public final class ChipBlueprintItem extends Item {

    public ChipBlueprintItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        Player player = context.getPlayer();
        if (player == null) {
            return InteractionResult.PASS;
        }
        if (!(level.getBlockEntity(pos) instanceof CircuitBoardBlockEntity clicked)) {
            return InteractionResult.PASS;
        }
        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        CircuitBoardBlockEntity leader = clicked.resolveLeader();
        if (leader == null) {
            return InteractionResult.FAIL;
        }
        ItemStack stack = context.getItemInHand();

        if (player.isShiftKeyDown()) {
            CompoundTag boardTag = BoardNbtCodec.write(leader.board().copyCleanUnbaked());
            CompoundTag wrapper = new CompoundTag();
            wrapper.put("SavedBoard", boardTag);
            stack.set(DataComponents.CUSTOM_DATA, CustomData.of(wrapper));
            player.displayClientMessage(Component.literal(String.format(
                    "[ChipFactory] Saved Blueprint (%d blocks, %d components)",
                    leader.board().footprint().blockCount(),
                    leader.board().components().size())), false);
            return InteractionResult.CONSUME;
        }

        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        if (data == null || !data.copyTag().contains("SavedBoard")) {
            player.displayClientMessage(Component.literal(
                    "[ChipFactory] Blueprint is empty. Shift+Right-click a Circuit Board to copy."), false);
            return InteractionResult.CONSUME;
        }

        CompoundTag saved = data.copyTag().getCompound("SavedBoard");
        boolean stamped = leader.applyBlueprint(saved);
        if (stamped) {
            player.displayClientMessage(Component.literal(
                    "[ChipFactory] Stamped Blueprint onto Circuit Board!"), false);
        } else {
            player.displayClientMessage(Component.literal(
                    "[ChipFactory] Footprint mismatch! Target board must have the exact same block shape."), false);
        }
        return InteractionResult.CONSUME;
    }
}
