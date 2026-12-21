package com.del.simple_inventory_sorter.client;

import com.del.simple_inventory_sorter.SimpleInventorySorter;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;

@Mod(value = SimpleInventorySorter.MOD_ID, dist = Dist.CLIENT)
public final class ClientInit {
    public ClientInit(IEventBus modBus, ModContainer container) {
        modBus.addListener(KeyBindings::register);
        container.registerExtensionPoint(IConfigScreenFactory.class, (mod, parent) -> new SorterConfigScreen(parent));
    }
}
