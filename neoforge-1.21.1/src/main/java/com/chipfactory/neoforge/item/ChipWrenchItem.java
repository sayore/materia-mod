package com.chipfactory.neoforge.item;

import com.chipfactory.core.board.BoardState;
import com.chipfactory.neoforge.blockentity.CircuitBoardBlockEntity;
import com.chipfactory.neoforge.compat.SableCompat;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;

/**
 * Interactive tool for inspecting and baking/encasing multiblock Circuit Boards.
 * <ul>
 *     <li>Right-click: Inspect board footprint, state, and live/certified throughput.</li>
 *     <li>Shift + Right-click: Toggle Encased (Baked O(1)) <-> Unbaked mode.</li>
 * </ul>
 */
public final class ChipWrenchItem extends Item {

    public ChipWrenchItem(Properties properties) {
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

        if (player.isShiftKeyDown()) {
            boolean nowBaked = leader.toggleBake();
            if (nowBaked) {
                var profileOpt = leader.board().bakedProfile();
                double outPerSec = profileOpt.map(p -> p.totalOutputPerSecond()).orElse(0.0);
                player.displayClientMessage(Component.literal(
                        String.format("[ChipFactory] Board ENCASED & BAKED (%d blocks, %.2f atoms/s out)",
                                leader.board().footprint().blockCount(), outPerSec)), false);
            } else {
                player.displayClientMessage(Component.literal(
                        "[ChipFactory] Board UNENCASED (Live 2D simulation active)"), false);
            }
            return InteractionResult.CONSUME;
        }

        // Inspect mode
        var board = leader.board();
        boolean subLevel = SableCompat.isOnSubLevel(level, leader.getBlockPos());
        String status = board.state() == BoardState.BAKED ? "BAKED (O(1))" : "UNBAKED (Live)";
        String rateInfo = board.bakedProfile()
                .map(p -> String.format(" | In: %.2f/s, Out: %.2f/s",
                        p.totalInputPerSecond(), p.totalOutputPerSecond()))
                .orElse("");
        String subInfo = subLevel ? " [Sable Sub-Level]" : "";

        player.displayClientMessage(Component.literal(String.format(
                "[ChipFactory] %s | %d blocks (%d micro-tiles)%s%s",
                status,
                board.footprint().blockCount(),
                board.footprint().microTileCount(),
                rateInfo,
                subInfo)), false);
        return InteractionResult.CONSUME;
    }
}
