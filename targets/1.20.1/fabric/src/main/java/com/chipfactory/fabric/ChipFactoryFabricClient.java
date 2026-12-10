package com.chipfactory.fabric;

import com.chipfactory.common.blockentity.CircuitBoardBlockEntity;
import com.chipfactory.common.client.CircuitBoardRenderer;
import com.chipfactory.common.client.CircuitBoardScreen;
import com.chipfactory.common.client.ClientHooks;
import com.chipfactory.common.network.ModNetworking;
import com.chipfactory.common.registry.ModBlockEntities;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderers;
import net.minecraft.network.FriendlyByteBuf;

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
        ChipFactoryFabric.setClientSender(payload -> {
            FriendlyByteBuf buf = PacketByteBufs.create();
            if (payload instanceof ModNetworking.BoardEditPayload p) {
                p.encode(buf);
                ClientPlayNetworking.send(ModNetworking.BoardEditPayload.ID, buf);
            } else if (payload instanceof ModNetworking.BoardToggleBakePayload p) {
                p.encode(buf);
                ClientPlayNetworking.send(ModNetworking.BoardToggleBakePayload.ID, buf);
            } else if (payload instanceof ModNetworking.BoardConfigPayload p) {
                p.encode(buf);
                ClientPlayNetworking.send(ModNetworking.BoardConfigPayload.ID, buf);
            } else if (payload instanceof ModNetworking.BoardUndoPayload p) {
                p.encode(buf);
                ClientPlayNetworking.send(ModNetworking.BoardUndoPayload.ID, buf);
            }
        });
        ClientPlayNetworking.registerGlobalReceiver(ModNetworking.BoardAtomsDeltaPayload.ID, (client, h, buf, s) -> {
            var p = ModNetworking.BoardAtomsDeltaPayload.decode(buf);
            client.execute(() -> ClientHooks.handleAtomsDelta(p));
        });
        BlockEntityRenderers.register(ModBlockEntities.CIRCUIT_BOARD.get(), CircuitBoardRenderer::new);
    }
}
