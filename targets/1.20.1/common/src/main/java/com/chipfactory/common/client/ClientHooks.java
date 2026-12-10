package com.chipfactory.common.client;

import com.chipfactory.common.network.ModNetworking;
import net.minecraft.core.BlockPos;

import java.util.function.Consumer;

/**
 * Isolated client-only hooks invoked behind {@code level.isClientSide()} guards.
 */
public final class ClientHooks {
    private static Consumer<BlockPos> openBoardEditorHandler = pos -> {};
    private static Consumer<ModNetworking.BoardAtomsDeltaPayload> atomsDeltaHandler = p -> {};

    private ClientHooks() {}

    public static void initClient(
            Consumer<BlockPos> openEditor,
            Consumer<ModNetworking.BoardAtomsDeltaPayload> atomsDelta
    ) {
        openBoardEditorHandler = openEditor;
        atomsDeltaHandler = atomsDelta;
    }

    public static void openBoardEditor(BlockPos leaderPos) {
        openBoardEditorHandler.accept(leaderPos);
    }

    public static void handleAtomsDelta(ModNetworking.BoardAtomsDeltaPayload payload) {
        atomsDeltaHandler.accept(payload);
    }
}
