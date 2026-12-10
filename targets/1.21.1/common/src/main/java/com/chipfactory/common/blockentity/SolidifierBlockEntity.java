package com.chipfactory.common.blockentity;

import com.chipfactory.common.registry.ModBlockEntities;
import com.chipfactory.common.registry.ModItems;
import com.chipfactory.core.atom.AtomId;
import com.chipfactory.core.atom.StandardAtoms;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

import java.util.Map;
import java.util.function.Supplier;

/**
 * Micro -> Macro Solidifier.
 */
public final class SolidifierBlockEntity extends BlockEntity implements WorldlyContainer {
    private static final int[] SLOTS = new int[]{0};

    private static final Map<AtomId, Supplier<Item>> ATOM_TO_ITEM = Map.of(
            StandardAtoms.SMELTED_IRON, () -> Items.IRON_INGOT,
            StandardAtoms.SMELTED_GOLD, () -> Items.GOLD_INGOT,
            StandardAtoms.SMELTED_COPPER, () -> Items.COPPER_INGOT,
            StandardAtoms.SILICON_WAFER, () -> Items.QUARTZ,
            StandardAtoms.CONDUCTIVE_REDSTONE, () -> Items.REDSTONE,
            StandardAtoms.SMELTED_STEEL, () -> Items.NETHERITE_SCRAP,
            StandardAtoms.MICRO_CIRCUIT, () -> ModItems.CIRCUIT_BOARD.get(),
            StandardAtoms.TIER1_WASHER_PART, () -> ModItems.TIER1_WASHER_PART.get(),
            StandardAtoms.TIER2_WASHER_PART, () -> ModItems.TIER2_WASHER_PART.get()
    );

    private ItemStack stored = ItemStack.EMPTY;

    public SolidifierBlockEntity(BlockPos pos, BlockState blockState) {
        super(ModBlockEntities.SOLIDIFIER.get(), pos, blockState);
    }

    public ItemStack extractAll() {
        if (stored.isEmpty()) return ItemStack.EMPTY;
        ItemStack out = stored.copy();
        stored = ItemStack.EMPTY;
        setChanged();
        return out;
    }

    private boolean canAcceptOutput(ItemStack candidate) {
        if (stored.isEmpty()) return true;
        return ItemStack.isSameItemSameComponents(stored, candidate)
                && stored.getCount() + candidate.getCount() <= stored.getMaxStackSize();
    }

    private void acceptOutput(ItemStack candidate) {
        if (stored.isEmpty()) {
            stored = candidate.copy();
        } else {
            stored.grow(candidate.getCount());
        }
        setChanged();
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, SolidifierBlockEntity be) {
        for (Direction dir : Direction.Plane.HORIZONTAL) {
            BlockPos neighborPos = pos.relative(dir);
            if (!(level.getBlockEntity(neighborPos) instanceof CircuitBoardBlockEntity boardBe)) {
                continue;
            }
            for (var entry : ATOM_TO_ITEM.entrySet()) {
                ItemStack candidate = new ItemStack(entry.getValue().get(), 1);
                if (!be.canAcceptOutput(candidate)) {
                    continue;
                }
                long taken = boardBe.extractExternalAtoms(dir.getOpposite(), entry.getKey(), 1L);
                if (taken == 1L) {
                    be.acceptOutput(candidate);
                    return;
                }
            }
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (!stored.isEmpty()) {
            tag.put("Item", stored.save(registries));
        }
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        stored = tag.contains("Item") ? ItemStack.parseOptional(registries, tag.getCompound("Item")) : ItemStack.EMPTY;
    }

    @Override public int[] getSlotsForFace(Direction side) { return SLOTS; }
    @Override public boolean canPlaceItemThroughFace(int idx, ItemStack stack, @Nullable Direction dir) { return false; }
    @Override public boolean canTakeItemThroughFace(int idx, ItemStack stack, Direction dir) { return idx == 0; }
    @Override public int getContainerSize() { return 1; }
    @Override public boolean isEmpty() { return stored.isEmpty(); }
    @Override public ItemStack getItem(int slot) { return slot == 0 ? stored : ItemStack.EMPTY; }
    @Override public ItemStack removeItem(int slot, int amount) {
        if (slot != 0 || stored.isEmpty()) return ItemStack.EMPTY;
        ItemStack out = stored.split(amount);
        if (stored.isEmpty()) stored = ItemStack.EMPTY;
        setChanged();
        return out;
    }
    @Override public ItemStack removeItemNoUpdate(int slot) {
        if (slot != 0) return ItemStack.EMPTY;
        ItemStack out = stored;
        stored = ItemStack.EMPTY;
        return out;
    }
    @Override public void setItem(int slot, ItemStack stack) {
        if (slot == 0) {
            stored = stack;
            setChanged();
        }
    }
    @Override public boolean stillValid(Player player) { return true; }
    @Override public void clearContent() { stored = ItemStack.EMPTY; setChanged(); }
}
