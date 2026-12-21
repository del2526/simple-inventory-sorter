package com.del.simple_inventory_sorter;

import com.del.simple_inventory_sorter.client.ClientInit;
import com.del.simple_inventory_sorter.config.ClientConfig;
import com.del.simple_inventory_sorter.network.Network;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.loading.FMLEnvironment;

@Mod(SimpleInventorySorter.MOD_ID)
public final class SimpleInventorySorter {
    public static final String MOD_ID = "simple_inventory_sorter";

    public SimpleInventorySorter() {
        Network.register();
        ModLoadingContext.get().registerConfig(ModConfig.Type.CLIENT, ClientConfig.SPEC);
        if (FMLEnvironment.dist == Dist.CLIENT) {
            ClientInit.init();
        }
    }
}
