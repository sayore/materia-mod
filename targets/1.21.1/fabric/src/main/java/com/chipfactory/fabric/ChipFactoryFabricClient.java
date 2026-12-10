package com.chipfactory.fabric;

import com.chipfactory.common.blockentity.CircuitBoardBlockEntity;
import com.chipfactory.common.client.CircuitBoardRenderer;
import com.chipfactory.common.client.CircuitBoardScreen;
import com.chipfactory.common.client.ClientHooks;
import com.chipfactory.common.network.ModNetworking;
import com.chipfactory.common.registry.ModBlockEntities;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderers;

public final class ChipFactoryFabricClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        ClientHooks.initClient(
                pos -> Minecraft.getInstance().setScreen(new CircuitBoardScreen(pos)),
                payload -> {
                    var level = Minecraft.getInstance().level;
                    if (level != null && level.getBlockEntity(payload.leaderPos()) instanceof CircuitBoardBlockEntity be) {
                        be.applyClientAtomsDelta(payload.entries());
                    }
                }
        );
        ChipFactoryFabric.setClientSender(ClientPlayNetworking::send);
        ClientPlayNetworking.registerGlobalReceiver(ModNetworking.BoardAtomsDeltaPayload.TYPE,
                (p, ctx) -> ctx.client().execute(() -> ClientHooks.handleAtomsDelta(p)));
        BlockEntityRenderers.register(ModBlockEntities.CIRCUIT_BOARD.get(), CircuitBoardRenderer::new);
    }
}
