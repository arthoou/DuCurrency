package com.arthou.ducurrency;

import com.arthou.ducurrency.compat.waystones.WaystonesCompat;
import com.arthou.ducurrency.network.CurrencyNetwork;
import com.arthou.ducurrency.registry.CurrencyCreativeTabs;
import com.arthou.ducurrency.registry.CurrencyItems;
import com.arthou.ducurrency.server.CurrencyServerEvents;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;

@Mod(DuCurrency.MOD_ID)
public final class DuCurrency {
    public static final String MOD_ID = "ducurrency";

    public DuCurrency(IEventBus modBus) {
        CurrencyItems.register(modBus);
        CurrencyCreativeTabs.register(modBus);
        modBus.addListener(CurrencyNetwork::register);

        NeoForge.EVENT_BUS.addListener(CurrencyServerEvents::onPlayerLoggedIn);
        NeoForge.EVENT_BUS.addListener(CurrencyServerEvents::onPlayerRespawn);

        if (ModList.get().isLoaded("waystones")) {
            WaystonesCompat.register();
        }

    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MOD_ID, path);
    }
}
