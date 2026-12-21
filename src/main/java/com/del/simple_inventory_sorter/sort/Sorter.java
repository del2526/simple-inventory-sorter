package com.del.simple_inventory_sorter.sort;

import com.mojang.logging.LogUtils;
import it.unimi.dsi.fastutil.ints.Int2IntMap;
import it.unimi.dsi.fastutil.objects.Object2IntMap;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.resources.ResourceLocation;
import org.slf4j.Logger;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;

public final class Sorter {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final int UNRANKED = Integer.MAX_VALUE;

    private Sorter() {
    }

    private static final class Kind {
        final ItemStack proto;
        long total;
        int rank;

        Kind(ItemStack proto, long total, int rank) {
            this.proto = proto;
            this.total = total;
            this.rank = rank;
        }
    }

    public record Plan(List<Slot> order, ItemStack[] result) {
    }

    public static Plan plan(List<Slot> group, SortMode mode, Int2IntMap ranks) {
        List<Slot> order = orderSlots(group, mode);
        if (order.isEmpty()) {
            return null;
        }
        boolean[] lineStart = lineStarts(order, mode);

        List<Kind> kinds = collect(order, ranks);
        if (kinds.isEmpty()) {
            return null;
        }
        kinds.sort(KIND_ORDER);

        ItemStack[] result = plan(order, lineStart, kinds, mode);
        if (result == null || !conserves(kinds, result)) {
            return null;
        }
        return new Plan(order, result);
    }

    public static boolean sort(List<Slot> group, SortMode mode, Int2IntMap ranks) {
        Plan plan = plan(group, mode, ranks);
        return plan != null && apply(plan.order(), plan.result());
    }

    static List<Slot> orderSlots(List<Slot> group, SortMode mode) {
        List<Slot> order = new ArrayList<>(group);
        if (mode == SortMode.COLUMNS) {
            order.sort(Comparator.comparingInt((Slot s) -> s.x).thenComparingInt(s -> s.y));
        } else {
            order.sort(Comparator.comparingInt((Slot s) -> s.y).thenComparingInt(s -> s.x));
        }
        return order;
    }

    static boolean[] lineStarts(List<Slot> order, SortMode mode) {
        boolean[] lineStart = new boolean[order.size()];
        for (int i = 0; i < order.size(); i++) {
            lineStart[i] = i == 0 || lineOf(order.get(i), mode) != lineOf(order.get(i - 1), mode);
        }
        return lineStart;
    }

    private static int lineOf(Slot slot, SortMode mode) {
        return mode == SortMode.COLUMNS ? slot.x : slot.y;
    }

    private static List<Kind> collect(List<Slot> order, Int2IntMap ranks) {
        List<Kind> kinds = new ArrayList<>();
        for (Slot slot : order) {
            ItemStack stack = slot.getItem();
            if (stack.isEmpty()) {
                continue;
            }
            int rank = ranks.getOrDefault(slot.index, UNRANKED);
            Kind found = null;
            for (Kind kind : kinds) {
                if (ItemStack.isSameItemSameComponents(kind.proto, stack)) {
                    found = kind;
                    break;
                }
            }
            if (found == null) {
                kinds.add(new Kind(stack.copyWithCount(1), stack.getCount(), rank));
            } else {
                found.total += stack.getCount();
                found.rank = Math.min(found.rank, rank);
            }
        }
        return kinds;
    }

    private static ItemStack[] plan(List<Slot> order, boolean[] lineStart, List<Kind> kinds, SortMode mode) {
        int size = order.size();
        ItemStack[] result = new ItemStack[size];
        Arrays.fill(result, ItemStack.EMPTY);
        boolean[] blocked = new boolean[size];
        int cursor = 0;
        Item previous = null;
        for (int k = 0; k < kinds.size(); k++) {
            Kind kind = kinds.get(k);
            Item item = kind.proto.getItem();
            if (mode != SortMode.SORT && previous != null && item != previous && cursor < size && !lineStart[cursor]) {
                int next = nextLineStart(lineStart, cursor);
                if (next >= 0 && size - next >= stacksNeeded(kinds, k)) {
                    cursor = next;
                }
            }
            previous = item;
            Arrays.fill(blocked, false);
            long remaining = kind.total;
            while (remaining > 0) {
                int pos = findTarget(order, result, blocked, kind.proto, cursor);
                if (pos < 0) {
                    return null;
                }
                int max = order.get(pos).getMaxStackSize(kind.proto);
                if (max <= 0) {
                    blocked[pos] = true;
                    continue;
                }
                int count = (int) Math.min(remaining, max);
                result[pos] = kind.proto.copyWithCount(count);
                remaining -= count;
                cursor = pos + 1;
            }
        }
        return result;
    }

    private static int nextLineStart(boolean[] lineStart, int from) {
        for (int i = from + 1; i < lineStart.length; i++) {
            if (lineStart[i]) {
                return i;
            }
        }
        return -1;
    }

    private static long stacksNeeded(List<Kind> kinds, int from) {
        long needed = 0;
        for (int i = from; i < kinds.size(); i++) {
            Kind kind = kinds.get(i);
            int max = Math.max(1, kind.proto.getMaxStackSize());
            needed += (kind.total + max - 1) / max;
        }
        return needed;
    }

    private static int findTarget(List<Slot> order, ItemStack[] result, boolean[] blocked, ItemStack proto, int cursor) {
        int size = order.size();
        for (int step = 0; step < size; step++) {
            int pos = (cursor + step) % size;
            if (!result[pos].isEmpty() || blocked[pos]) {
                continue;
            }
            if (order.get(pos).mayPlace(proto)) {
                return pos;
            }
            blocked[pos] = true;
        }
        return -1;
    }

    private static boolean conserves(List<Kind> kinds, ItemStack[] result) {
        for (Kind kind : kinds) {
            long placed = 0;
            for (ItemStack stack : result) {
                if (!stack.isEmpty() && ItemStack.isSameItemSameComponents(kind.proto, stack)) {
                    placed += stack.getCount();
                }
            }
            if (placed != kind.total) {
                LOGGER.error("Sort plan does not keep item counts, aborting");
                return false;
            }
        }
        return true;
    }

    private static boolean apply(List<Slot> order, ItemStack[] result) {
        ItemStack[] original = new ItemStack[order.size()];
        for (int i = 0; i < order.size(); i++) {
            original[i] = order.get(i).getItem().copy();
        }
        int changed = -1;
        try {
            for (int i = 0; i < order.size(); i++) {
                changed = i;
                Slot slot = order.get(i);
                if (!ItemStack.matches(slot.getItem(), result[i])) {
                    slot.set(result[i]);
                }
            }
            return true;
        } catch (RuntimeException e) {
            LOGGER.error("Failed to apply sort, restoring slots", e);
            for (int i = 0; i <= changed; i++) {
                try {
                    order.get(i).set(original[i]);
                } catch (RuntimeException restoreError) {
                    LOGGER.error("Failed to restore slot {}", order.get(i).index, restoreError);
                }
            }
            return false;
        }
    }

    private static final Comparator<Kind> KIND_ORDER = (a, b) -> {
        int c = Integer.compare(a.rank, b.rank);
        if (c != 0) {
            return c;
        }
        Item itemA = a.proto.getItem();
        Item itemB = b.proto.getItem();
        if (itemA != itemB) {
            return idOf(itemA).compareTo(idOf(itemB));
        }
        return compareSameItem(a.proto, b.proto);
    };

    private static String idOf(Item item) {
        ResourceLocation id = BuiltInRegistries.ITEM.getKey(item);
        return id.toString();
    }

    static int compareSameItem(ItemStack a, ItemStack b) {
        int c = Boolean.compare(b.has(DataComponents.CUSTOM_NAME), a.has(DataComponents.CUSTOM_NAME));
        if (c != 0) {
            return c;
        }
        ItemEnchantments enchA = EnchantmentHelper.getEnchantmentsForCrafting(a);
        ItemEnchantments enchB = EnchantmentHelper.getEnchantmentsForCrafting(b);
        c = Integer.compare(enchB.size(), enchA.size());
        if (c != 0) {
            return c;
        }
        if (!enchA.isEmpty()) {
            Object2IntMap.Entry<Holder<Enchantment>> topA = highest(enchA);
            Object2IntMap.Entry<Holder<Enchantment>> topB = highest(enchB);
            c = enchantmentId(topA.getKey()).compareTo(enchantmentId(topB.getKey()));
            if (c != 0) {
                return c;
            }
            c = Integer.compare(topB.getIntValue(), topA.getIntValue());
            if (c != 0) {
                return c;
            }
        }
        c = Integer.compare(a.getDamageValue(), b.getDamageValue());
        if (c != 0) {
            return c;
        }
        c = a.getHoverName().getString().compareTo(b.getHoverName().getString());
        if (c != 0) {
            return c;
        }
        return a.getComponentsPatch().toString().compareTo(b.getComponentsPatch().toString());
    }

    private static Object2IntMap.Entry<Holder<Enchantment>> highest(ItemEnchantments enchantments) {
        Object2IntMap.Entry<Holder<Enchantment>> best = null;
        for (Object2IntMap.Entry<Holder<Enchantment>> entry : enchantments.entrySet()) {
            if (best == null || entry.getIntValue() > best.getIntValue()
                    || (entry.getIntValue() == best.getIntValue() && enchantmentId(entry.getKey()).compareTo(enchantmentId(best.getKey())) < 0)) {
                best = entry;
            }
        }
        return best;
    }

    private static String enchantmentId(Holder<Enchantment> enchantment) {
        return enchantment.unwrapKey().map(key -> key.location().toString()).orElse("");
    }
}
