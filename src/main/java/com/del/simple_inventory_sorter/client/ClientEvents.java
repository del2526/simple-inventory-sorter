package com.del.simple_inventory_sorter.client;

import com.del.simple_inventory_sorter.SimpleInventorySorter;
import com.del.simple_inventory_sorter.network.Network;
import com.del.simple_inventory_sorter.network.SortRequestPacket;
import com.del.simple_inventory_sorter.sort.ClickSorter;
import com.del.simple_inventory_sorter.sort.SlotGroups;
import com.del.simple_inventory_sorter.sort.SortMode;
import com.mojang.blaze3d.platform.InputConstants;
import it.unimi.dsi.fastutil.ints.Int2IntMap;
import it.unimi.dsi.fastutil.ints.Int2IntOpenHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.events.ContainerEventHandler;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.Slot;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.List;

@EventBusSubscriber(modid = SimpleInventorySorter.MOD_ID, value = Dist.CLIENT)
public final class ClientEvents {
    private record Placed(List<Slot> group, List<SortButton> buttons, int minY, int maxX) {
    }

    private static Screen currentScreen;
    private static List<Placed> placed = List.of();
    private static int[] currentOffset = {0, 0};
    private static int lastLeft;
    private static int lastTop;

    private ClientEvents() {
    }

    @SubscribeEvent
    public static void onScreenInit(ScreenEvent.Init.Post event) {
        currentScreen = null;
        placed = List.of();
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null || !(event.getScreen() instanceof AbstractContainerScreen<?> screen) || !ScreenTargets.isActive(screen)) {
            return;
        }
        List<Placed> list = new ArrayList<>();
        for (List<Slot> group : ScreenTargets.buttonGroups(screen, player)) {
            List<SortButton> buttons = new ArrayList<>();
            for (SortMode mode : SortMode.values()) {
                if (ScreenTargets.isShown(mode)) {
                    SortButton button = new SortButton(mode, () -> requestSort(screen, group, mode));
                    buttons.add(button);
                    event.addListener(button);
                }
            }
            if (!buttons.isEmpty()) {
                int minY = Integer.MAX_VALUE;
                int maxX = Integer.MIN_VALUE;
                for (Slot slot : group) {
                    minY = Math.min(minY, slot.y);
                    maxX = Math.max(maxX, slot.x);
                }
                list.add(new Placed(group, buttons, minY, maxX));
            }
        }
        if (list.isEmpty()) {
            return;
        }
        currentScreen = screen;
        placed = list;
        currentOffset = ScreenTargets.offset(screen);
        layout(screen);
    }

    @SubscribeEvent
    public static void onScreenRender(ScreenEvent.Render.Pre event) {
        if (event.getScreen() == currentScreen && currentScreen instanceof AbstractContainerScreen<?> screen
                && (screen.getGuiLeft() != lastLeft || screen.getGuiTop() != lastTop)) {
            layout(screen);
        }
    }

    @SubscribeEvent
    public static void onScreenClosing(ScreenEvent.Closing event) {
        if (event.getScreen() == currentScreen) {
            currentScreen = null;
            placed = List.of();
        }
    }

    @SubscribeEvent
    public static void onLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
        currentScreen = null;
        placed = List.of();
        CreativeOrder.clear();
    }

    @SubscribeEvent
    public static void onKeyPressed(ScreenEvent.KeyPressed.Post event) {
        if (!isTyping(event.getScreen()) && handleKey(event.getScreen(), InputConstants.getKey(event.getKeyCode(), event.getScanCode()))) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onMousePressed(ScreenEvent.MouseButtonPressed.Pre event) {
        if (handleKey(event.getScreen(), InputConstants.Type.MOUSE.getOrCreate(event.getButton()))) {
            event.setCanceled(true);
        }
    }

    private static void layout(AbstractContainerScreen<?> screen) {
        lastLeft = screen.getGuiLeft();
        lastTop = screen.getGuiTop();
        for (Placed entry : placed) {
            int count = entry.buttons().size();
            int width = count * SortButton.SIZE + (count - 1) * SortButton.GAP;
            int x = lastLeft + entry.maxX() + 17 - width + currentOffset[0];
            int y = lastTop + entry.minY() - 3 - SortButton.SIZE + currentOffset[1];
            for (int i = 0; i < count; i++) {
                SortButton button = entry.buttons().get(i);
                button.setX(x + i * (SortButton.SIZE + SortButton.GAP));
                button.setY(y);
            }
        }
    }

    private static Int2IntMap ranks(List<Slot> group) {
        Int2IntMap ranks = new Int2IntOpenHashMap();
        for (Slot slot : group) {
            if (slot.hasItem()) {
                int rank = CreativeOrder.rankOf(slot.getItem());
                if (rank >= 0) {
                    ranks.put(slot.index, rank);
                }
            }
        }
        return ranks;
    }

    private static boolean isTyping(Screen screen) {
        GuiEventListener focused = screen.getFocused();
        while (focused instanceof ContainerEventHandler container && container.getFocused() != null) {
            focused = container.getFocused();
        }
        return focused instanceof EditBox editBox && editBox.isVisible() && editBox.canConsumeInput();
    }

    private static boolean handleKey(Screen screen, InputConstants.Key key) {
        if (!(screen instanceof AbstractContainerScreen<?> containerScreen)) {
            return false;
        }
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null) {
            return false;
        }
        for (SortMode mode : SortMode.values()) {
            if (!KeyBindings.get(mode).isActiveAndMatches(key)) {
                continue;
            }
            Slot hovered = containerScreen.getSlotUnderMouse();
            if (hovered == null || !ScreenTargets.isActive(containerScreen)) {
                return false;
            }
            List<Slot> group = ScreenTargets.keyTarget(containerScreen, hovered, player);
            if (group.isEmpty()) {
                return false;
            }
            requestSort(containerScreen, group, mode);
            return true;
        }
        return false;
    }

    private static void requestSort(AbstractContainerScreen<?> screen, List<Slot> group, SortMode mode) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null || player.isSpectator()) {
            return;
        }
        AbstractContainerMenu menu = screen.getMenu();
        Slot anchor = null;
        for (Slot slot : group) {
            if (SlotGroups.isSortable(slot, player)) {
                anchor = slot;
                break;
            }
        }
        if (anchor == null) {
            return;
        }
        List<Slot> current = SlotGroups.groupOf(menu, anchor, player);
        CreativeOrder.refresh(player);
        ClientPacketListener connection = Minecraft.getInstance().getConnection();
        if (connection == null) {
            return;
        }
        if (!Network.isServerPresent(connection)) {
            MultiPlayerGameMode gameMode = Minecraft.getInstance().gameMode;
            if (gameMode != null) {
                ClickSorter.sort(menu, current, mode, ClientEvents::ranks,
                        slot -> gameMode.handleInventoryMouseClick(menu.containerId, slot.index, 0, ClickType.PICKUP, player));
            }
            return;
        }
        Int2IntMap ranks = ranks(current);
        int[] rankSlots = new int[ranks.size()];
        int[] rankValues = new int[ranks.size()];
        int i = 0;
        for (Int2IntMap.Entry entry : ranks.int2IntEntrySet()) {
            rankSlots[i] = entry.getIntKey();
            rankValues[i] = entry.getIntValue();
            i++;
        }
        PacketDistributor.sendToServer(new SortRequestPacket(menu.containerId, anchor.index, mode, rankSlots, rankValues));
    }
}
