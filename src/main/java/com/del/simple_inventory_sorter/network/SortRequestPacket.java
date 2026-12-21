package com.del.simple_inventory_sorter.network;

import com.del.simple_inventory_sorter.SimpleInventorySorter;
import com.del.simple_inventory_sorter.sort.SlotGroups;
import com.del.simple_inventory_sorter.sort.SortMode;
import com.del.simple_inventory_sorter.sort.Sorter;
import io.netty.handler.codec.DecoderException;
import it.unimi.dsi.fastutil.ints.Int2IntMap;
import it.unimi.dsi.fastutil.ints.Int2IntOpenHashMap;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

public record SortRequestPacket(int containerId, int slotIndex, SortMode mode, int[] rankSlots, int[] ranks) implements CustomPacketPayload {
    public static final Type<SortRequestPacket> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(SimpleInventorySorter.MOD_ID, "sort"));
    public static final StreamCodec<FriendlyByteBuf, SortRequestPacket> STREAM_CODEC = StreamCodec.of((buf, packet) -> packet.encode(buf), SortRequestPacket::decode);

    private static final int MAX_ENTRIES = 4096;
    private static final int COOLDOWN_TICKS = 2;
    private static final Map<ServerPlayer, Integer> LAST_SORT = new WeakHashMap<>();

    public void encode(FriendlyByteBuf buf) {
        buf.writeVarInt(containerId);
        buf.writeVarInt(slotIndex);
        buf.writeEnum(mode);
        buf.writeVarInt(rankSlots.length);
        for (int i = 0; i < rankSlots.length; i++) {
            buf.writeVarInt(rankSlots[i]);
            buf.writeVarInt(ranks[i]);
        }
    }

    public static SortRequestPacket decode(FriendlyByteBuf buf) {
        int containerId = buf.readVarInt();
        int slotIndex = buf.readVarInt();
        SortMode mode = buf.readEnum(SortMode.class);
        int size = buf.readVarInt();
        if (size < 0 || size > MAX_ENTRIES) {
            throw new DecoderException("Too many entries: " + size);
        }
        int[] rankSlots = new int[size];
        int[] ranks = new int[size];
        for (int i = 0; i < size; i++) {
            rankSlots[i] = buf.readVarInt();
            ranks[i] = buf.readVarInt();
        }
        return new SortRequestPacket(containerId, slotIndex, mode, rankSlots, ranks);
    }

    @Override
    public Type<SortRequestPacket> type() {
        return TYPE;
    }

    public static void handle(SortRequestPacket packet, IPayloadContext context) {
        if (!(context.player() instanceof ServerPlayer player) || player.isSpectator()) {
            return;
        }
        int now = player.server.getTickCount();
        Integer last = LAST_SORT.get(player);
        if (last != null && now - last < COOLDOWN_TICKS && now >= last) {
            return;
        }
        LAST_SORT.put(player, now);
        AbstractContainerMenu menu = player.containerMenu;
        if (menu == null || menu.containerId != packet.containerId() || !menu.stillValid(player)) {
            return;
        }
        if (packet.slotIndex() < 0 || packet.slotIndex() >= menu.slots.size()) {
            return;
        }
        Slot target = menu.getSlot(packet.slotIndex());
        List<Slot> group = SlotGroups.groupOf(menu, target, player);
        if (group.isEmpty()) {
            return;
        }
        Int2IntMap ranks = new Int2IntOpenHashMap();
        for (int i = 0; i < packet.rankSlots().length; i++) {
            if (packet.ranks()[i] >= 0) {
                ranks.put(packet.rankSlots()[i], packet.ranks()[i]);
            }
        }
        if (Sorter.sort(group, packet.mode(), ranks)) {
            menu.broadcastChanges();
        }
    }
}
