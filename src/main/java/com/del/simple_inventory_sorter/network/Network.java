package com.del.simple_inventory_sorter.network;

import net.neoforged.neoforge.common.extensions.ICommonPacketListener;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

public final class Network {
    private static final String PROTOCOL_VERSION = "1";

    private Network() {
    }

    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar(PROTOCOL_VERSION)
                .optional()
                .playToServer(SortRequestPacket.TYPE, SortRequestPacket.STREAM_CODEC, SortRequestPacket::handle);
    }

    public static boolean isServerPresent(ICommonPacketListener listener) {
        return listener != null && listener.hasChannel(SortRequestPacket.TYPE);
    }
}
