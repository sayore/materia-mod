package com.chipfactory.neoforge.block;

import net.minecraft.world.level.block.Block;

/**
 * Passive industrial radiator block that increases the thermal cooling capacity
 * of adjacent {@link CircuitBoardBlock} multiblocks (+40 W per heatsink).
 */
public final class HeatsinkBlock extends Block {

    public HeatsinkBlock(Properties properties) {
        super(properties);
    }
}
