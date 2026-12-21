package com.del.simple_inventory_sorter.sort;

import it.unimi.dsi.fastutil.ints.IntOpenHashSet;
import it.unimi.dsi.fastutil.ints.IntSet;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.items.IItemHandlerModifiable;
import net.neoforged.neoforge.items.SlotItemHandler;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

public final class SlotGroups {
    private static ItemStack probe;

    private SlotGroups() {
    }

    private static ItemStack probe() {
        ItemStack stack = probe;
        if (stack == null) {
            stack = new ItemStack(Items.COBBLESTONE);
            probe = stack;
        }
        return stack;
    }

    public static Object keyOf(Slot slot) {
        if (slot instanceof SlotItemHandler handlerSlot) {
            return handlerSlot.getItemHandler();
        }
        return slot.container;
    }

    public static boolean isPlayerInventory(Slot slot, Player player) {
        return slot.container == player.getInventory();
    }

    public static boolean isPlayerMain(Slot slot, Player player) {
        int index = slot.getContainerSlot();
        return isPlayerInventory(slot, player) && index >= 9 && index < 36;
    }

    public static boolean isSortable(Slot slot, Player player) {
        if (!slot.isActive()) {
            return false;
        }
        if (isPlayerInventory(slot, player) && !isPlayerMain(slot, player)) {
            return false;
        }
        if (slot instanceof SlotItemHandler handlerSlot && !(handlerSlot.getItemHandler() instanceof IItemHandlerModifiable)) {
            return false;
        }
        if (!slot.mayPlace(probe())) {
            return false;
        }
        return !slot.hasItem() || slot.allowModification(player);
    }

    public static List<Slot> groupOf(AbstractContainerMenu menu, Slot target, Player player) {
        if (!isSortable(target, player)) {
            return List.of();
        }
        Object key = keyOf(target);
        List<Slot> group = new ArrayList<>();
        IntSet seen = new IntOpenHashSet();
        for (Slot slot : menu.slots) {
            if (keyOf(slot) == key && isSortable(slot, player) && seen.add(slot.getContainerSlot())) {
                group.add(slot);
            }
        }
        return group;
    }

    public static List<List<Slot>> allGroups(AbstractContainerMenu menu, Player player) {
        Map<Object, List<Slot>> groups = new IdentityHashMap<>();
        Map<Object, IntSet> seen = new IdentityHashMap<>();
        List<Object> order = new ArrayList<>();
        for (Slot slot : menu.slots) {
            if (!isSortable(slot, player)) {
                continue;
            }
            Object key = keyOf(slot);
            if (!seen.computeIfAbsent(key, k -> new IntOpenHashSet()).add(slot.getContainerSlot())) {
                continue;
            }
            groups.computeIfAbsent(key, k -> {
                order.add(k);
                return new ArrayList<>();
            }).add(slot);
        }
        List<List<Slot>> result = new ArrayList<>();
        for (Object key : order) {
            result.add(groups.get(key));
        }
        return result;
    }
}
