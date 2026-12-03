package com.arthou.ducurrency.registry;

import com.arthou.ducurrency.DuCurrency;
import com.arthou.ducurrency.item.AdminPanelItem;
import net.minecraft.world.item.Item;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class CurrencyItems {
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(DuCurrency.MOD_ID);

    public static final DeferredItem<Item> ADMIN_PANEL = ITEMS.register(
        "admin_panel",
        () -> new AdminPanelItem(new Item.Properties().stacksTo(1).fireResistant())
    );

    private CurrencyItems() {
    }

    public static void register(IEventBus modBus) {
        ITEMS.register(modBus);
    }
}
