package com.del.simple_inventory_sorter.config;

import net.minecraftforge.common.ForgeConfigSpec;

import java.util.List;

public final class ClientConfig {
    public static final ForgeConfigSpec SPEC;
    public static final ForgeConfigSpec.BooleanValue SHOW_SORT;
    public static final ForgeConfigSpec.BooleanValue SHOW_COLUMNS;
    public static final ForgeConfigSpec.BooleanValue SHOW_ROWS;
    public static final ForgeConfigSpec.BooleanValue SHOW_PLAYER_INVENTORY_IN_CONTAINERS;
    public static final ForgeConfigSpec.IntValue OFFSET_X;
    public static final ForgeConfigSpec.IntValue OFFSET_Y;
    public static final ForgeConfigSpec.ConfigValue<List<? extends String>> SCREEN_OFFSETS;
    public static final ForgeConfigSpec.ConfigValue<List<? extends String>> EXCLUDED_SCREENS;
    public static final ForgeConfigSpec.ConfigValue<List<? extends String>> FORCED_SCREENS;

    static {
        ForgeConfigSpec.Builder builder = new ForgeConfigSpec.Builder();

        builder.push("buttons");
        SHOW_SORT = builder
                .comment("Show the \"Sort\" button")
                .define("showSortButton", true);
        SHOW_COLUMNS = builder
                .comment("Show the \"Sort into Columns\" button")
                .define("showColumnsButton", true);
        SHOW_ROWS = builder
                .comment("Show the \"Sort into Rows\" button")
                .define("showRowsButton", true);
        SHOW_PLAYER_INVENTORY_IN_CONTAINERS = builder
                .comment("Show buttons for your own inventory while a chest or other container screen is open",
                        "If false, they are only shown in the player inventory screen (key bindings still work)")
                .define("showPlayerInventoryButtonsInContainers", true);
        builder.pop();

        builder.push("position");
        OFFSET_X = builder
                .comment("Horizontal offset added to every button position")
                .defineInRange("offsetX", 0, -1000, 1000);
        OFFSET_Y = builder
                .comment("Vertical offset added to every button position")
                .defineInRange("offsetY", 0, -1000, 1000);
        SCREEN_OFFSETS = builder
                .comment("Additional offsets for specific screens, format: \"screen_id=x,y\"",
                        "Example: [\"minecraft:generic_9x3=0,-2\"]")
                .defineListAllowEmpty(List.of("screenOffsets"), () -> List.of(), o -> o instanceof String s && ScreenOffset.parse(s) != null);
        builder.pop();

        builder.push("screens");
        EXCLUDED_SCREENS = builder
                .comment("Screens where this mod does nothing (no buttons, key bindings disabled)",
                        "Screen IDs are menu type IDs, for example:",
                        "  minecraft:inventory (player inventory), minecraft:generic_9x3 (chest, barrel, ender chest),",
                        "  minecraft:generic_9x6 (large chest), minecraft:shulker_box",
                        "Screens without a menu type are identified by the screen class name")
                .defineListAllowEmpty(List.of("excluded"), () -> List.of(), o -> o instanceof String);
        FORCED_SCREENS = builder
                .comment("Screens where every sortable slot group gets buttons, even if it is not detected automatically",
                        "Only slots that accept any item are sorted; special slots are left untouched")
                .defineListAllowEmpty(List.of("forced"), () -> List.of(), o -> o instanceof String);
        builder.pop();

        SPEC = builder.build();
    }

    private ClientConfig() {
    }

    public record ScreenOffset(String screenId, int x, int y) {
        public static ScreenOffset parse(String entry) {
            int eq = entry.lastIndexOf('=');
            if (eq <= 0) {
                return null;
            }
            String[] parts = entry.substring(eq + 1).split(",");
            if (parts.length != 2) {
                return null;
            }
            try {
                return new ScreenOffset(entry.substring(0, eq).trim(), Integer.parseInt(parts[0].trim()), Integer.parseInt(parts[1].trim()));
            } catch (NumberFormatException e) {
                return null;
            }
        }
    }
}
