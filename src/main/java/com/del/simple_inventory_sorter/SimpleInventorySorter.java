package com.del.simple_inventory_sorter;

import com.del.simple_inventory_sorter.config.ClientConfig;
import com.del.simple_inventory_sorter.network.Network;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;

@Mod(SimpleInventorySorter.MOD_ID)
public final class SimpleInventorySorter {
    public static final String MOD_ID = "simple_inventory_sorter";

    public SimpleInventorySorter(IEventBus modBus, ModContainer container) {
        modBus.addListener(Network::register);
        container.registerConfig(ModConfig.Type.CLIENT, ClientConfig.SPEC);
    }
}
