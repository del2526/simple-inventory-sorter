package com.del.simple_inventory_sorter.client;

import com.mojang.logging.LogUtils;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.flag.FeatureFlagSet;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.CreativeModeTabRegistry;
import org.slf4j.Logger;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.lang.reflect.Field;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.Map;

public final class CreativeOrder {
    private static final Logger LOGGER = LogUtils.getLogger();

    private record StackKey(Item item, CompoundTag tag) {
    }

    private static Map<Item, Integer> itemRanks = Map.of();
    private static Map<StackKey, Integer> exactRanks = Map.of();
    private static CreativeModeTab.ItemDisplayParameters builtFor;
    private static Field generatorField;
    private static MethodHandle buildHook;
    private static boolean buildHookResolved;

    private CreativeOrder() {
    }

    public static void refresh(LocalPlayer player) {
        Minecraft minecraft = Minecraft.getInstance();
        FeatureFlagSet features = player.connection.enabledFeatures();
        boolean permissions = player.canUseGameMasterBlocks() && minecraft.options.operatorItemsTab().get();
        HolderLookup.Provider holders = player.level().registryAccess();
        if (builtFor == null || builtFor.needsUpdate(features, permissions, holders)) {
            builtFor = new CreativeModeTab.ItemDisplayParameters(features, permissions, holders);
            build(builtFor);
        }
    }

    public static void clear() {
        itemRanks = Map.of();
        exactRanks = Map.of();
        builtFor = null;
    }

    private static Field generatorField() {
        if (generatorField == null) {
            for (String name : new String[]{"f_256824_", "displayItemsGenerator"}) {
                try {
                    Field field = CreativeModeTab.class.getDeclaredField(name);
                    field.setAccessible(true);
                    generatorField = field;
                    break;
                } catch (NoSuchFieldException ignored) {
                }
            }
        }
        return generatorField;
    }

    private static MethodHandle buildHook() {
        if (!buildHookResolved) {
            buildHookResolved = true;
            MethodType type = MethodType.methodType(void.class, CreativeModeTab.class, ResourceKey.class,
                    CreativeModeTab.DisplayItemsGenerator.class, CreativeModeTab.ItemDisplayParameters.class, CreativeModeTab.Output.class);
            for (String owner : new String[]{"net.minecraftforge.common.ForgeHooks", "net.minecraftforge.client.ForgeHooksClient"}) {
                try {
                    buildHook = MethodHandles.publicLookup().findStatic(Class.forName(owner), "onCreativeModeTabBuildContents", type);
                    break;
                } catch (ReflectiveOperationException ignored) {
                }
            }
        }
        return buildHook;
    }

    private static void build(CreativeModeTab.ItemDisplayParameters params) {
        Field field = generatorField();
        if (field == null) {
            LOGGER.warn("Creative tab contents are not accessible, sorting by item ID");
            itemRanks = Map.of();
            exactRanks = Map.of();
            return;
        }
        Map<Item, Integer> items = new IdentityHashMap<>();
        Map<StackKey, Integer> exact = new HashMap<>();
        int[] index = {0};
        for (CreativeModeTab tab : CreativeModeTabRegistry.getSortedCreativeModeTabs()) {
            if (tab.getType() != CreativeModeTab.Type.CATEGORY) {
                continue;
            }
            ResourceKey<CreativeModeTab> key = BuiltInRegistries.CREATIVE_MODE_TAB.getResourceKey(tab).orElse(null);
            if (key == null) {
                continue;
            }
            CreativeModeTab.Output output = (stack, visibility) -> {
                if (visibility == CreativeModeTab.TabVisibility.SEARCH_TAB_ONLY || stack.isEmpty()
                        || !stack.getItem().isEnabled(params.enabledFeatures())) {
                    return;
                }
                items.putIfAbsent(stack.getItem(), index[0]);
                exact.putIfAbsent(new StackKey(stack.getItem(), stack.getTag()), index[0]);
                index[0]++;
            };
            try {
                CreativeModeTab.DisplayItemsGenerator generator = (CreativeModeTab.DisplayItemsGenerator) field.get(tab);
                MethodHandle hook = buildHook();
                if (hook != null) {
                    hook.invoke(tab, key, generator, params, output);
                } else {
                    generator.accept(params, output);
                }
            } catch (VirtualMachineError e) {
                throw e;
            } catch (Throwable e) {
                LOGGER.warn("Failed to read creative tab {} for sort order", key.location(), e);
            }
        }
        itemRanks = items;
        exactRanks = exact;
    }

    public static int rankOf(ItemStack stack) {
        Integer rank = exactRanks.get(new StackKey(stack.getItem(), stack.getTag()));
        if (rank == null) {
            rank = itemRanks.get(stack.getItem());
        }
        return rank == null ? -1 : rank;
    }
}
