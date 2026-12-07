package com.chipfactory.neoforge.item;

import com.chipfactory.neoforge.network.ModNetworking;
import com.chipfactory.neoforge.registry.ModItems;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Engineer's Chip Case: single-item pocket inventory storing all micro-components
 * (belts, splitters, washers, sifters, ovens, resistors, power terminals, ports).
 * Right-click absorbs loose washer parts from the player's inventory and prints a summary.
 */
public final class ChipCaseItem extends Item {

    private static final String TAG_PARTS = "Parts";

    public ChipCaseItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack caseStack = player.getItemInHand(hand);
        if (!level.isClientSide()) {
            int absorbed = absorbLooseParts(player, caseStack);
            int total = totalStored(caseStack);
            player.displayClientMessage(Component.literal(String.format(
                    "[Chip Case] %d parts stored%s",
                    total, absorbed > 0 ? " (+" + absorbed + " absorbed)" : "")), true);
        }
        return InteractionResultHolder.sidedSuccess(caseStack, level.isClientSide());
    }

    @Override
    public void appendHoverText(
            ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag
    ) {
        CompoundTag parts = getPartsTag(stack);
        int total = totalStored(stack);
        tooltip.add(Component.literal("§7Stored Micro-Parts: §e" + total));
        int shown = 0;
        for (String key : parts.getAllKeys()) {
            int count = parts.getInt(key);
            if (count > 0) {
                tooltip.add(Component.literal("  §8• §f" + key + " §7×" + count));
                if (++shown >= 5) {
                    if (parts.getAllKeys().size() > 5) {
                        tooltip.add(Component.literal("  §8...and more"));
                    }
                    break;
                }
            }
        }
    }

    public static @Nullable ItemStack findInInventory(Player player) {
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack st = player.getInventory().getItem(i);
            if (st.getItem() instanceof ChipCaseItem) {
                return st;
            }
        }
        return null;
    }

    public static int getPartCount(Player player, String key) {
        ItemStack caseStack = findInInventory(player);
        int inCase = caseStack != null ? getPartsTag(caseStack).getInt(key) : 0;
        if ("washer_lv1".equals(key)) {
            inCase += countLooseItem(player, ModItems.TIER1_WASHER_PART.get());
        } else if ("washer_lv2".equals(key)) {
            inCase += countLooseItem(player, ModItems.TIER2_WASHER_PART.get());
        }
        return inCase;
    }

    public static boolean consumePart(Player player, String key) {
        ItemStack caseStack = findInInventory(player);
        if (caseStack != null) {
            CompoundTag parts = getPartsTag(caseStack);
            int cur = parts.getInt(key);
            if (cur > 0) {
                parts.putInt(key, cur - 1);
                savePartsTag(caseStack, parts);
                return true;
            }
        }
        if ("washer_lv1".equals(key)) {
            return consumeLooseItem(player, ModItems.TIER1_WASHER_PART.get());
        }
        if ("washer_lv2".equals(key)) {
            return consumeLooseItem(player, ModItems.TIER2_WASHER_PART.get());
        }
        return false;
    }

    public static void refundPart(Player player, String key) {
        ItemStack caseStack = findInInventory(player);
        if (caseStack != null) {
            CompoundTag parts = getPartsTag(caseStack);
            parts.putInt(key, parts.getInt(key) + 1);
            savePartsTag(caseStack, parts);
            return;
        }
        if ("washer_lv1".equals(key)) {
            giveOrDrop(player, new ItemStack(ModItems.TIER1_WASHER_PART.get(), 1));
        } else if ("washer_lv2".equals(key)) {
            giveOrDrop(player, new ItemStack(ModItems.TIER2_WASHER_PART.get(), 1));
        }
    }

    public static @Nullable String toolToPartKey(ModNetworking.EditTool tool) {
        return switch (tool) {
            case BELT -> "belt";
            case BELT_T2 -> "belt_t2";
            case BELT_T3 -> "belt_t3";
            case UNDERGROUND_IN, UNDERGROUND_OUT -> "underground";
            case SPLITTER -> "splitter";
            case WASHER_LV0 -> "washer_lv0";
            case WASHER_LV1 -> "washer_lv1";
            case WASHER_LV2 -> "washer_lv2";
            case SIFTER -> "sifter";
            case OVEN -> "oven";
            case FABRICATOR -> "fabricator";
            case TRASH -> "trash";
            case INPUT_PORT, OUTPUT_PORT -> "port";
            case POWER_SOURCE, POWER_SOURCE_5V, POWER_SOURCE_24V -> "power_source";
            case POWER_TRACE -> "power_trace";
            case RESISTOR, RESISTOR_1, RESISTOR_5, RESISTOR_10 -> "resistor";
            case ERASE -> null;
        };
    }

    private static int absorbLooseParts(Player player, ItemStack caseStack) {
        CompoundTag parts = getPartsTag(caseStack);
        int absorbed = 0;
        var inv = player.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack st = inv.getItem(i);
            if (st.is(ModItems.TIER1_WASHER_PART.get())) {
                parts.putInt("washer_lv1", parts.getInt("washer_lv1") + st.getCount());
                absorbed += st.getCount();
                inv.setItem(i, ItemStack.EMPTY);
            } else if (st.is(ModItems.TIER2_WASHER_PART.get())) {
                parts.putInt("washer_lv2", parts.getInt("washer_lv2") + st.getCount());
                absorbed += st.getCount();
                inv.setItem(i, ItemStack.EMPTY);
            }
        }
        if (absorbed > 0) {
            savePartsTag(caseStack, parts);
        }
        return absorbed;
    }

    private static CompoundTag getPartsTag(ItemStack stack) {
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        if (data == null) {
            return new CompoundTag();
        }
        CompoundTag root = data.copyTag();
        return root.contains(TAG_PARTS) ? root.getCompound(TAG_PARTS).copy() : new CompoundTag();
    }

    private static void savePartsTag(ItemStack stack, CompoundTag parts) {
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        CompoundTag root = data != null ? data.copyTag() : new CompoundTag();
        root.put(TAG_PARTS, parts);
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(root));
    }

    private static int totalStored(ItemStack stack) {
        CompoundTag parts = getPartsTag(stack);
        int sum = 0;
        for (String k : parts.getAllKeys()) {
            sum += parts.getInt(k);
        }
        return sum;
    }

    private static int countLooseItem(Player player, Item item) {
        int total = 0;
        var inv = player.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack st = inv.getItem(i);
            if (st.is(item)) total += st.getCount();
        }
        return total;
    }

    private static boolean consumeLooseItem(Player player, Item item) {
        var inv = player.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack st = inv.getItem(i);
            if (st.is(item) && st.getCount() > 0) {
                st.shrink(1);
                return true;
            }
        }
        return false;
    }

    private static void giveOrDrop(Player player, ItemStack stack) {
        if (!player.getInventory().add(stack)) {
            player.drop(stack, false);
        }
    }
}
