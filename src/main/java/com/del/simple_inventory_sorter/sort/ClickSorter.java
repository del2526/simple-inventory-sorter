package com.del.simple_inventory_sorter.sort;

import it.unimi.dsi.fastutil.ints.Int2IntMap;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

public final class ClickSorter {
    private static final int MAX_CLICKS = 4096;

    public interface Clicker {
        void click(Slot slot);
    }

    private static final class Counter {
        final Clicker clicker;
        int clicks;

        Counter(Clicker clicker) {
            this.clicker = clicker;
        }

        void click(Slot slot) {
            clicks++;
            clicker.click(slot);
        }
    }

    private ClickSorter() {
    }

    public static boolean sort(AbstractContainerMenu menu, List<Slot> group, SortMode mode, Function<List<Slot>, Int2IntMap> ranker, Clicker clicker) {
        if (group.isEmpty() || !menu.getCarried().isEmpty() || !canSort(group)) {
            return false;
        }
        Counter counter = new Counter(clicker);
        boolean ok = merge(menu, group, counter);
        if (ok) {
            Sorter.Plan plan = Sorter.plan(group, mode, ranker.apply(group));
            ok = plan != null && sameStacks(plan) && permute(menu, plan, counter);
        }
        release(menu, group, counter);
        return ok;
    }

    private static boolean canSort(List<Slot> group) {
        int max = group.get(0).getMaxStackSize();
        List<ItemStack> kinds = new ArrayList<>();
        for (Slot slot : group) {
            if (slot.getMaxStackSize() != max) {
                return false;
            }
            ItemStack stack = slot.getItem();
            if (stack.isEmpty()) {
                continue;
            }
            if (stack.is(Items.BUNDLE)) {
                return false;
            }
            boolean known = false;
            for (ItemStack kind : kinds) {
                if (ItemStack.isSameItemSameComponents(kind, stack)) {
                    known = true;
                    break;
                }
            }
            if (!known) {
                kinds.add(stack);
            }
        }
        for (ItemStack kind : kinds) {
            for (Slot slot : group) {
                if (!slot.mayPlace(kind)) {
                    return false;
                }
            }
        }
        return true;
    }

    private static int limit(Slot slot, ItemStack stack) {
        return Math.min(slot.getMaxStackSize(), stack.getMaxStackSize());
    }

    private static boolean isPartial(Slot slot) {
        ItemStack stack = slot.getItem();
        return !stack.isEmpty() && stack.getCount() < limit(slot, stack);
    }

    private static int countPartials(List<Slot> group) {
        int count = 0;
        for (Slot slot : group) {
            if (isPartial(slot)) {
                count++;
            }
        }
        return count;
    }

    private static boolean merge(AbstractContainerMenu menu, List<Slot> group, Counter counter) {
        while (counter.clicks < MAX_CLICKS) {
            Slot first = null;
            Slot last = null;
            for (int i = 0; i < group.size() && last == null; i++) {
                Slot a = group.get(i);
                if (!isPartial(a)) {
                    continue;
                }
                for (int j = group.size() - 1; j > i; j--) {
                    Slot b = group.get(j);
                    if (isPartial(b) && ItemStack.isSameItemSameComponents(a.getItem(), b.getItem())) {
                        first = a;
                        last = b;
                        break;
                    }
                }
            }
            if (last == null) {
                return true;
            }
            int before = countPartials(group);
            counter.click(first);
            counter.click(last);
            if (!menu.getCarried().isEmpty()) {
                counter.click(first);
            }
            if (!menu.getCarried().isEmpty() || countPartials(group) >= before) {
                return false;
            }
        }
        return false;
    }

    private static boolean exact(ItemStack a, ItemStack b) {
        return ItemStack.isSameItemSameComponents(a, b) && a.getCount() == b.getCount();
    }

    private static boolean sameStacks(Sorter.Plan plan) {
        List<ItemStack> current = new ArrayList<>();
        for (Slot slot : plan.order()) {
            if (slot.hasItem()) {
                current.add(slot.getItem());
            }
        }
        int targets = 0;
        for (ItemStack target : plan.result()) {
            if (target.isEmpty()) {
                continue;
            }
            targets++;
            boolean found = false;
            for (int i = 0; i < current.size(); i++) {
                if (exact(current.get(i), target)) {
                    current.remove(i);
                    found = true;
                    break;
                }
            }
            if (!found) {
                return false;
            }
        }
        return current.isEmpty() && targets > 0;
    }

    private static boolean permute(AbstractContainerMenu menu, Sorter.Plan plan, Counter counter) {
        List<Slot> order = plan.order();
        ItemStack[] targets = plan.result();
        int size = order.size();
        boolean[] done = new boolean[size];
        for (int i = 0; i < size; i++) {
            ItemStack target = targets[i];
            if (target.isEmpty()) {
                continue;
            }
            Slot slot = order.get(i);
            ItemStack current = slot.getItem();
            if (exact(current, target)) {
                done[i] = true;
                continue;
            }
            Slot source = null;
            for (int k = 0; k < size; k++) {
                if (k != i && !done[k] && exact(order.get(k).getItem(), target)) {
                    source = order.get(k);
                    break;
                }
            }
            if (source == null || counter.clicks >= MAX_CLICKS) {
                return false;
            }
            if (current.isEmpty()) {
                counter.click(source);
                counter.click(slot);
            } else if (!ItemStack.isSameItemSameComponents(current, target)) {
                counter.click(source);
                counter.click(slot);
                counter.click(source);
            } else if (current.getCount() > target.getCount()) {
                counter.click(slot);
                counter.click(source);
                counter.click(slot);
            } else {
                counter.click(source);
                counter.click(slot);
                counter.click(source);
            }
            if (!menu.getCarried().isEmpty() || !exact(slot.getItem(), target)) {
                return false;
            }
            done[i] = true;
        }
        return true;
    }

    private static void release(AbstractContainerMenu menu, List<Slot> group, Counter counter) {
        ItemStack carried = menu.getCarried();
        if (carried.isEmpty()) {
            return;
        }
        for (Slot slot : group) {
            if (!slot.hasItem() && slot.mayPlace(carried)) {
                counter.click(slot);
                return;
            }
        }
    }
}
