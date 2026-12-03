package com.arthou.ducurrency.compat.waystones;

import com.arthou.ducurrency.data.CurrencySavedData;
import com.arthou.ducurrency.network.CurrencyNetwork;
import com.arthou.ducurrency.util.MoneyFormat;
import net.blay09.mods.waystones.api.requirement.WarpRequirement;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

import java.util.List;

public final class DuCurrencyWaystoneRequirement implements WarpRequirement {
    private final long costCents;
    private boolean consumed;

    public DuCurrencyWaystoneRequirement(long costCents) {
        this.costCents = costCents;
    }

    public long costCents() {
        return costCents;
    }

    @Override
    public boolean canAfford(Player player) {
        if (isEmpty() || player.getAbilities().instabuild) {
            return true;
        }

        if (!(player instanceof ServerPlayer serverPlayer)) {
            return true;
        }

        return CurrencySavedData.get(serverPlayer.server).getBalance(serverPlayer.getUUID()) >= costCents;
    }

    @Override
    public void consume(Player player) {
        if (isEmpty() || consumed || player.getAbilities().instabuild || !(player instanceof ServerPlayer serverPlayer)) {
            return;
        }

        CurrencySavedData data = CurrencySavedData.get(serverPlayer.server);
        long balance = data.getBalance(serverPlayer.getUUID());
        if (balance < costCents) {
            return;
        }

        data.setBalance(serverPlayer.getUUID(), balance - costCents);
        CurrencyNetwork.sync(serverPlayer);
        consumed = true;
    }

    @Override
    public void rollback(Player player) {
        if (!consumed || player.getAbilities().instabuild || !(player instanceof ServerPlayer serverPlayer)) {
            return;
        }

        CurrencySavedData data = CurrencySavedData.get(serverPlayer.server);
        data.setBalance(serverPlayer.getUUID(), data.getBalance(serverPlayer.getUUID()) + costCents);
        CurrencyNetwork.sync(serverPlayer);
        consumed = false;
    }

    @Override
    public void appendHoverText(Player player, List<Component> tooltip) {
        if (!isEmpty()) {
            tooltip.add(Component.translatable("message.ducurrency.waystones.cost", MoneyFormat.currency(costCents)).withStyle(ChatFormatting.GOLD));
        }
    }

    @Override
    public boolean isEmpty() {
        return costCents <= 0L;
    }
}
