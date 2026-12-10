package com.chipfactory.common.blockentity;

import com.chipfactory.common.registry.ModBlockEntities;
import com.chipfactory.core.atom.AtomId;
import com.chipfactory.core.atom.StandardAtoms;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/**
 * Tag-driven Macro -> Micro Dissolver.
 */
public final class DissolverBlockEntity extends BlockEntity implements WorldlyContainer {
    private static final int[] SLOTS = new int[]{0};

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

    private ItemStack stored = ItemStack.EMPTY;
    private int cooldown = 0;

    public DissolverBlockEntity(BlockPos pos, BlockState blockState) {
        super(ModBlockEntities.DISSOLVER.get(), pos, blockState);
    }

    public ItemStack insertOne(ItemStack stack) {
        if (stack.isEmpty()) return stack;
        if (stored.isEmpty()) {
            stored = stack.copy();
            setChanged();
            return ItemStack.EMPTY;
        }
        if (ItemStack.isSameItemSameComponents(stored, stack) && stored.getCount() < stored.getMaxStackSize()) {
            int canAdd = Math.min(stack.getCount(), stored.getMaxStackSize() - stored.getCount());
            stored.grow(canAdd);
            setChanged();
            ItemStack rem = stack.copy();
            rem.shrink(canAdd);
            return rem;
        }
        return stack;
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, DissolverBlockEntity be) {
        if (be.cooldown > 0) {
            be.cooldown--;
            return;
        }
        if (be.stored.isEmpty()) return;

        DissolveOutput output = resolveDissolveOutput(be.stored);
        if (output == null) return;

        for (Direction dir : Direction.Plane.HORIZONTAL) {
            BlockPos neighborPos = pos.relative(dir);
            if (level.getBlockEntity(neighborPos) instanceof CircuitBoardBlockEntity boardBe) {
                if (!boardBe.canReceiveExternalAtoms(dir.getOpposite(), output.atom(), output.amount())) {
                    continue;
                }
                long accepted = boardBe.receiveExternalAtoms(dir.getOpposite(), output.atom(), output.amount());
                if (accepted == output.amount()) {
                    be.stored.shrink(1);
                    if (be.stored.isEmpty()) be.stored = ItemStack.EMPTY;
                    be.cooldown = 10;
                    be.setChanged();
                    return;
                }
            }
        }
    }

    private record DissolveOutput(AtomId atom, long amount) {}

    private static DissolveOutput resolveDissolveOutput(ItemStack stack) {
        if (stack.is(RAW_IRON_TAG) || stack.is(Items.RAW_IRON)) {
            return new DissolveOutput(StandardAtoms.RAW_IRON, StandardAtoms.DEFAULT_DISSOLVE_ATOMS);
        }
        if (stack.is(RAW_IRON_BLOCK_TAG) || stack.is(Items.RAW_IRON_BLOCK)) {
            return new DissolveOutput(StandardAtoms.RAW_IRON, StandardAtoms.DEFAULT_DISSOLVE_ATOMS * 9L);
        }
        if (stack.is(RAW_GOLD_TAG) || stack.is(Items.RAW_GOLD)) {
            return new DissolveOutput(StandardAtoms.RAW_GOLD, StandardAtoms.DEFAULT_DISSOLVE_ATOMS);
        }
        if (stack.is(RAW_GOLD_BLOCK_TAG) || stack.is(Items.RAW_GOLD_BLOCK)) {
            return new DissolveOutput(StandardAtoms.RAW_GOLD, StandardAtoms.DEFAULT_DISSOLVE_ATOMS * 9L);
        }
        if (stack.is(RAW_COPPER_TAG) || stack.is(Items.RAW_COPPER)) {
            return new DissolveOutput(StandardAtoms.RAW_COPPER, StandardAtoms.DEFAULT_DISSOLVE_ATOMS);
        }
        if (stack.is(RAW_COPPER_BLOCK_TAG) || stack.is(Items.RAW_COPPER_BLOCK)) {
            return new DissolveOutput(StandardAtoms.RAW_COPPER, StandardAtoms.DEFAULT_DISSOLVE_ATOMS * 9L);
        }
        if (stack.is(QUARTZ_TAG) || stack.is(SAND_TAG) || stack.is(Items.QUARTZ) || stack.is(Items.SAND) || stack.is(Items.RED_SAND)) {
            return new DissolveOutput(StandardAtoms.RAW_SILICATE, StandardAtoms.DEFAULT_DISSOLVE_ATOMS);
        }
        if (stack.is(REDSTONE_TAG) || stack.is(Items.REDSTONE)) {
            return new DissolveOutput(StandardAtoms.RAW_REDSTONE, StandardAtoms.DEFAULT_DISSOLVE_ATOMS);
        }
        if (stack.is(Items.REDSTONE_BLOCK)) {
            return new DissolveOutput(StandardAtoms.RAW_REDSTONE, StandardAtoms.DEFAULT_DISSOLVE_ATOMS * 9L);
        }
        if (stack.is(COAL_TAG) || stack.is(Items.COAL) || stack.is(Items.CHARCOAL)) {
            return new DissolveOutput(StandardAtoms.RAW_CARBON, StandardAtoms.DEFAULT_DISSOLVE_ATOMS);
        }
        if (stack.is(Items.COAL_BLOCK)) {
            return new DissolveOutput(StandardAtoms.RAW_CARBON, StandardAtoms.DEFAULT_DISSOLVE_ATOMS * 9L);
        }
        return null;
    }

    private static TagKey<Item> tag(String ns, String path) {
        return TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath(ns, path));
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (!stored.isEmpty()) {
            tag.put("Item", stored.save(registries));
        }
        tag.putInt("Cooldown", cooldown);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        stored = tag.contains("Item") ? ItemStack.parseOptional(registries, tag.getCompound("Item")) : ItemStack.EMPTY;
        cooldown = tag.getInt("Cooldown");
    }

    @Override public int[] getSlotsForFace(Direction side) { return SLOTS; }
    @Override public boolean canPlaceItemThroughFace(int idx, ItemStack stack, @Nullable Direction dir) { return idx == 0; }
    @Override public boolean canTakeItemThroughFace(int idx, ItemStack stack, Direction dir) { return false; }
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
