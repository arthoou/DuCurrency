package com.arthou.ducurrency.registry;

import com.arthou.ducurrency.DuCurrency;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class CurrencyCreativeTabs {
    private static final DeferredRegister<CreativeModeTab> TABS =
        DeferredRegister.create(Registries.CREATIVE_MODE_TAB, DuCurrency.MOD_ID);

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> ADMIN = TABS.register(
        "admin",
        () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.ducurrency.admin"))
            .icon(() -> new ItemStack(CurrencyItems.ADMIN_PANEL.get()))
            .displayItems((parameters, output) -> output.accept(CurrencyItems.ADMIN_PANEL.get()))
            .build()
    );

    private CurrencyCreativeTabs() {
    }

    public static void register(IEventBus modBus) {
        TABS.register(modBus);
    }
}
