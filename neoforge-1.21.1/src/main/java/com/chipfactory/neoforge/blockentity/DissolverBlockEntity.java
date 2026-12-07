package com.chipfactory.neoforge.blockentity;

import com.chipfactory.core.atom.AtomId;
import com.chipfactory.core.atom.StandardAtoms;
import com.chipfactory.neoforge.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.ItemStackHandler;

/**
 * Tag-driven Macro -> Micro Dissolver.
 * Breaks down raw ore items (256 atoms) and raw ore storage blocks (9 * 256 atoms)
 * and injects them into an adjacent {@link CircuitBoardBlockEntity}.
 */
public final class DissolverBlockEntity extends BlockEntity {

    private static final TagKey<Item> RAW_IRON_TAG = tag("c", "raw_materials/iron");
    private static final TagKey<Item> RAW_IRON_BLOCK_TAG = tag("c", "storage_blocks/raw_iron");
    private static final TagKey<Item> RAW_GOLD_TAG = tag("c", "raw_materials/gold");
    private static final TagKey<Item> RAW_GOLD_BLOCK_TAG = tag("c", "storage_blocks/raw_gold");
    private static final TagKey<Item> RAW_COPPER_TAG = tag("c", "raw_materials/copper");
    private static final TagKey<Item> RAW_COPPER_BLOCK_TAG = tag("c", "storage_blocks/raw_copper");
    private static final TagKey<Item> QUARTZ_TAG = tag("c", "gems/quartz");
    private static final TagKey<Item> SAND_TAG = tag("c", "sands");
    private static final TagKey<Item> REDSTONE_TAG = tag("c", "dusts/redstone");
    private static final TagKey<Item> COAL_TAG = ItemTags.COALS;

    private final ItemStackHandler itemHandler = new ItemStackHandler(1) {
        @Override
        protected void onContentsChanged(int slot) {
            setChanged();
        }
    };

    private int cooldown = 0;

    public DissolverBlockEntity(BlockPos pos, BlockState blockState) {
        super(ModBlockEntities.DISSOLVER.get(), pos, blockState);
    }

    public ItemStackHandler itemHandler() {
        return itemHandler;
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, DissolverBlockEntity be) {
        if (be.cooldown > 0) {
            be.cooldown--;
            return;
        }
        ItemStack stack = be.itemHandler.getStackInSlot(0);
        if (stack.isEmpty()) {
            return;
        }

        DissolveOutput output = resolveDissolveOutput(stack);
        if (output == null) {
            return;
        }

        // Push dissolved atoms into any adjacent horizontal Circuit Board
        for (Direction dir : Direction.Plane.HORIZONTAL) {
            BlockPos neighborPos = pos.relative(dir);
            if (level.getBlockEntity(neighborPos) instanceof CircuitBoardBlockEntity boardBe) {
                long accepted = boardBe.receiveExternalAtoms(dir.getOpposite(), output.atom(), output.amount());
                if (accepted == output.amount()) {
                    be.itemHandler.extractItem(0, 1, false);
                    be.cooldown = 10;
                    be.setChanged();
                    return;
                }
            }
        }
    }

    private record DissolveOutput(AtomId atom, long amount) {}

    private static DissolveOutput resolveDissolveOutput(ItemStack stack) {
        if (stack.is(RAW_IRON_TAG)) {
            return new DissolveOutput(StandardAtoms.RAW_IRON, StandardAtoms.DEFAULT_DISSOLVE_ATOMS);
        }
        if (stack.is(RAW_IRON_BLOCK_TAG)) {
            return new DissolveOutput(StandardAtoms.RAW_IRON, StandardAtoms.DEFAULT_DISSOLVE_ATOMS * 9L);
        }
        if (stack.is(RAW_GOLD_TAG)) {
            return new DissolveOutput(StandardAtoms.RAW_GOLD, StandardAtoms.DEFAULT_DISSOLVE_ATOMS);
        }
        if (stack.is(RAW_GOLD_BLOCK_TAG)) {
            return new DissolveOutput(StandardAtoms.RAW_GOLD, StandardAtoms.DEFAULT_DISSOLVE_ATOMS * 9L);
        }
        if (stack.is(RAW_COPPER_TAG)) {
            return new DissolveOutput(StandardAtoms.RAW_COPPER, StandardAtoms.DEFAULT_DISSOLVE_ATOMS);
        }
        if (stack.is(RAW_COPPER_BLOCK_TAG)) {
            return new DissolveOutput(StandardAtoms.RAW_COPPER, StandardAtoms.DEFAULT_DISSOLVE_ATOMS * 9L);
        }
        if (stack.is(QUARTZ_TAG) || stack.is(SAND_TAG)) {
            return new DissolveOutput(StandardAtoms.RAW_SILICATE, StandardAtoms.DEFAULT_DISSOLVE_ATOMS);
        }
        if (stack.is(REDSTONE_TAG)) {
            return new DissolveOutput(StandardAtoms.RAW_REDSTONE, StandardAtoms.DEFAULT_DISSOLVE_ATOMS);
        }
        if (stack.is(COAL_TAG)) {
            return new DissolveOutput(StandardAtoms.RAW_CARBON, StandardAtoms.DEFAULT_DISSOLVE_ATOMS);
        }
        return null;
    }

    private static TagKey<Item> tag(String ns, String path) {
        return ItemTags.create(ResourceLocation.fromNamespaceAndPath(ns, path));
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
