package com.del.simple_inventory_sorter.client;

import com.del.simple_inventory_sorter.SimpleInventorySorter;
import com.del.simple_inventory_sorter.sort.SortMode;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.settings.KeyConflictContext;

import java.util.EnumMap;
import java.util.Map;

public final class KeyBindings {
    private static final String CATEGORY = "key.categories." + SimpleInventorySorter.MOD_ID;
    private static final Map<SortMode, KeyMapping> KEYS = new EnumMap<>(SortMode.class);

    static {
        for (SortMode mode : SortMode.values()) {
            KEYS.put(mode, new KeyMapping("key." + SimpleInventorySorter.MOD_ID + "." + mode.getName(),
                    KeyConflictContext.GUI, InputConstants.UNKNOWN, CATEGORY));
        }
    }

    private KeyBindings() {
    }

    public static KeyMapping get(SortMode mode) {
        return KEYS.get(mode);
    }

    public static void register(RegisterKeyMappingsEvent event) {
        KEYS.values().forEach(event::register);
    }
}
