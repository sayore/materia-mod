package com.chipfactory.neoforge.blockentity;

import com.chipfactory.core.atom.AtomId;
import com.chipfactory.core.atom.StandardAtoms;
import com.chipfactory.neoforge.registry.ModBlockEntities;
import com.chipfactory.neoforge.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.ItemStackHandler;

import java.util.Map;
import java.util.function.Supplier;

/**
 * Micro -> Macro Solidifier.
 * Pulls smelted atoms or fabricated component parts from an adjacent {@link CircuitBoardBlockEntity}
 * and materializes standard Minecraft ingots or upgradable chip component items.
 */
public final class SolidifierBlockEntity extends BlockEntity {

    private static final Map<AtomId, Supplier<Item>> ATOM_TO_ITEM = Map.of(
            StandardAtoms.SMELTED_IRON, () -> Items.IRON_INGOT,
            StandardAtoms.SMELTED_GOLD, () -> Items.GOLD_INGOT,
            StandardAtoms.SMELTED_COPPER, () -> Items.COPPER_INGOT,
            StandardAtoms.SILICON_WAFER, () -> Items.QUARTZ,
            StandardAtoms.CONDUCTIVE_REDSTONE, () -> Items.REDSTONE,
            StandardAtoms.SMELTED_STEEL, () -> Items.NETHERITE_SCRAP,
            StandardAtoms.MICRO_CIRCUIT, () -> ModItems.CIRCUIT_BOARD.get(),
            StandardAtoms.TIER1_WASHER_PART, ModItems.TIER1_WASHER_PART,
            StandardAtoms.TIER2_WASHER_PART, ModItems.TIER2_WASHER_PART
    );

    private final ItemStackHandler itemHandler = new ItemStackHandler(1) {
        @Override
        protected void onContentsChanged(int slot) {
            setChanged();
        }
    };

    public SolidifierBlockEntity(BlockPos pos, BlockState blockState) {
        super(ModBlockEntities.SOLIDIFIER.get(), pos, blockState);
    }

    public ItemStackHandler itemHandler() {
        return itemHandler;
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, SolidifierBlockEntity be) {
        for (Direction dir : Direction.Plane.HORIZONTAL) {
            BlockPos neighborPos = pos.relative(dir);
            if (!(level.getBlockEntity(neighborPos) instanceof CircuitBoardBlockEntity boardBe)) {
                continue;
            }
            for (var entry : ATOM_TO_ITEM.entrySet()) {
                ItemStack candidate = new ItemStack(entry.getValue().get(), 1);
                if (!be.itemHandler.insertItem(0, candidate, true).isEmpty()) {
                    continue;
                }
                long taken = boardBe.extractExternalAtoms(dir.getOpposite(), entry.getKey(), 1L);
                if (taken == 1L) {
                    be.itemHandler.insertItem(0, candidate, false);
                    be.setChanged();
                    return;
                }
            }
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put("Inventory", itemHandler.serializeNBT(registries));
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        if (tag.contains("Inventory")) {
            itemHandler.deserializeNBT(registries, tag.getCompound("Inventory"));
        }
    }
}
