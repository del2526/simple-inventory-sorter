package com.del.simple_inventory_sorter.network;

import com.del.simple_inventory_sorter.SimpleInventorySorter;
import net.minecraft.network.Connection;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;

public final class Network {
    private static final String PROTOCOL_VERSION = "1";

    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(SimpleInventorySorter.MOD_ID, "main"),
            () -> PROTOCOL_VERSION,
            NetworkRegistry.acceptMissingOr(PROTOCOL_VERSION),
            NetworkRegistry.acceptMissingOr(PROTOCOL_VERSION));

    private Network() {
    }

    public static void register() {
        CHANNEL.messageBuilder(SortRequestPacket.class, 0, NetworkDirection.PLAY_TO_SERVER)
                .encoder(SortRequestPacket::encode)
                .decoder(SortRequestPacket::decode)
                .consumerMainThread(SortRequestPacket::handle)
                .add();
    }

    public static boolean isServerPresent(Connection connection) {
        return connection != null && CHANNEL.isRemotePresent(connection);
    }
}
