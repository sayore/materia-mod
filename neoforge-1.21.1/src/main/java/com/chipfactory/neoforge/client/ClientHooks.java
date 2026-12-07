package com.chipfactory.neoforge.client;

import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;

/**
 * Isolated client-only hooks invoked behind {@code level.isClientSide()} guards.
 */
public final class ClientHooks {

    private ClientHooks() {}

    public static void openBoardEditor(BlockPos leaderPos) {
        Minecraft.getInstance().setScreen(new CircuitBoardScreen(leaderPos));
    }
}
