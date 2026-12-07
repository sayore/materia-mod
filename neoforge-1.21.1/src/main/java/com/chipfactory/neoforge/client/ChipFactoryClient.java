package com.chipfactory.neoforge.client;

import com.chipfactory.neoforge.ChipFactoryMod;
import com.chipfactory.neoforge.registry.ModBlockEntities;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

@EventBusSubscriber(modid = ChipFactoryMod.MOD_ID, value = Dist.CLIENT)
public final class ChipFactoryClient {

    private ChipFactoryClient() {}

    @SubscribeEvent
    public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(ModBlockEntities.CIRCUIT_BOARD.get(), CircuitBoardRenderer::new);
    }
}
