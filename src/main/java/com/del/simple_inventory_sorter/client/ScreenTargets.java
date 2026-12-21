package com.del.simple_inventory_sorter.client;

import com.del.simple_inventory_sorter.config.ClientConfig;
import com.del.simple_inventory_sorter.sort.SlotGroups;
import com.del.simple_inventory_sorter.sort.SortMode;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.inventory.ResultContainer;
import net.minecraft.world.inventory.Slot;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

public final class ScreenTargets {
    public static final String PLAYER_INVENTORY_ID = "minecraft:inventory";
    private static final int SLOT_SPACING = 18;

    private ScreenTargets() {
    }

    public static String screenId(AbstractContainerScreen<?> screen) {
        AbstractContainerMenu menu = screen.getMenu();
        if (menu instanceof InventoryMenu) {
            return PLAYER_INVENTORY_ID;
        }
        try {
            ResourceLocation id = BuiltInRegistries.MENU.getKey(menu.getType());
            if (id != null) {
                return id.toString();
            }
        } catch (UnsupportedOperationException ignored) {
        }
        return screen.getClass().getName();
    }

    public static boolean isActive(AbstractContainerScreen<?> screen) {
        if (screen instanceof CreativeModeInventoryScreen) {
            return false;
        }
        if (Minecraft.getInstance().getConnection() == null) {
            return false;
        }
        return !ClientConfig.EXCLUDED_SCREENS.get().contains(screenId(screen));
    }

    public static boolean isShown(SortMode mode) {
        return switch (mode) {
            case SORT -> ClientConfig.SHOW_SORT.get();
            case COLUMNS -> ClientConfig.SHOW_COLUMNS.get();
            case ROWS -> ClientConfig.SHOW_ROWS.get();
        };
    }

    public static int[] offset(AbstractContainerScreen<?> screen) {
        int x = ClientConfig.OFFSET_X.get();
        int y = ClientConfig.OFFSET_Y.get();
        String id = screenId(screen);
        for (String entry : ClientConfig.SCREEN_OFFSETS.get()) {
            ClientConfig.ScreenOffset parsed = ClientConfig.ScreenOffset.parse(entry);
            if (parsed != null && parsed.screenId().equals(id)) {
                x += parsed.x();
                y += parsed.y();
            }
        }
        return new int[]{x, y};
    }

    public static List<List<Slot>> buttonGroups(AbstractContainerScreen<?> screen, Player player) {
        AbstractContainerMenu menu = screen.getMenu();
        boolean forced = isForced(screen);
        boolean showPlayer = menu instanceof InventoryMenu || ClientConfig.SHOW_PLAYER_INVENTORY_IN_CONTAINERS.get();
        List<List<Slot>> result = new ArrayList<>();
        for (List<Slot> group : SlotGroups.allGroups(menu, player)) {
            if (SlotGroups.isPlayerInventory(group.get(0), player)) {
                if (showPlayer) {
                    result.add(group);
                }
            } else if (forced || isStorageGrid(group)) {
                result.add(group);
            }
        }
        return result;
    }

    public static List<Slot> keyTarget(AbstractContainerScreen<?> screen, Slot hovered, Player player) {
        List<Slot> group = SlotGroups.groupOf(screen.getMenu(), hovered, player);
        if (group.isEmpty()) {
            return group;
        }
        if (SlotGroups.isPlayerInventory(hovered, player) || isForced(screen) || isStorageGrid(group)) {
            return group;
        }
        return List.of();
    }

    private static boolean isForced(AbstractContainerScreen<?> screen) {
        return ClientConfig.FORCED_SCREENS.get().contains(screenId(screen));
    }

    static boolean isStorageGrid(List<Slot> group) {
        Object key = SlotGroups.keyOf(group.get(0));
        if (key instanceof CraftingContainer || key instanceof ResultContainer || !(key instanceof Container || key instanceof net.neoforged.neoforge.items.IItemHandler)) {
            return false;
        }
        if (group.size() % 9 != 0) {
            return false;
        }
        Map<Integer, List<Integer>> rows = new TreeMap<>();
        for (Slot slot : group) {
            rows.computeIfAbsent(slot.y, k -> new ArrayList<>()).add(slot.x);
        }
        List<Integer> firstRow = null;
        Integer previousY = null;
        for (Map.Entry<Integer, List<Integer>> row : rows.entrySet()) {
            List<Integer> xs = row.getValue();
            xs.sort(Integer::compare);
            if (xs.size() < 9) {
                return false;
            }
            for (int i = 1; i < xs.size(); i++) {
                if (xs.get(i) - xs.get(i - 1) != SLOT_SPACING) {
                    return false;
                }
            }
            if (firstRow == null) {
                firstRow = xs;
            } else if (!firstRow.equals(xs)) {
                return false;
            }
            if (previousY != null && row.getKey() - previousY != SLOT_SPACING) {
                return false;
            }
            previousY = row.getKey();
        }
        return true;
    }
}
