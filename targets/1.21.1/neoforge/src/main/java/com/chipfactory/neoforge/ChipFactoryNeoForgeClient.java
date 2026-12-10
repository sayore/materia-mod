package com.chipfactory.neoforge;

import com.chipfactory.common.ChipFactoryMod;
import com.chipfactory.common.blockentity.CircuitBoardBlockEntity;
import com.chipfactory.common.client.CircuitBoardRenderer;
import com.chipfactory.common.client.CircuitBoardScreen;
import com.chipfactory.common.client.ClientHooks;
import com.chipfactory.common.registry.ModBlockEntities;
import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

@Mod(value = ChipFactoryMod.MOD_ID, dist = Dist.CLIENT)
public final class ChipFactoryNeoForgeClient {
    public ChipFactoryNeoForgeClient(IEventBus modEventBus) {
        ClientHooks.initClient(
                pos -> Minecraft.getInstance().setScreen(new CircuitBoardScreen(pos)),
                payload -> {
                    var level = Minecraft.getInstance().level;
                    if (level != null && level.getBlockEntity(payload.leaderPos()) instanceof CircuitBoardBlockEntity be) {
                        be.applyClientAtomsDelta(payload.entries());
                    }
                }
        );
        modEventBus.addListener(this::registerRenderers);
    }

    private void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(ModBlockEntities.CIRCUIT_BOARD.get(), CircuitBoardRenderer::new);
    }
}
