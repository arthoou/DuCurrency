package com.arthou.ducurrency.compat.waystones;

import com.arthou.ducurrency.data.CurrencySavedData;
import com.arthou.ducurrency.util.MoneyFormat;
import net.blay09.mods.balm.api.Balm;
import net.blay09.mods.balm.api.event.EventPriority;
import net.blay09.mods.waystones.api.event.WaystoneTeleportEvent;
import net.blay09.mods.waystones.api.requirement.WarpRequirement;
import net.blay09.mods.waystones.requirement.CombinedRequirement;
import net.blay09.mods.waystones.requirement.ExperienceLevelRequirement;
import net.blay09.mods.waystones.requirement.ExperiencePointsRequirement;
import net.blay09.mods.waystones.requirement.NoRequirement;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;

import java.util.ArrayList;
import java.util.List;

public final class WaystonesCompat {
    private WaystonesCompat() {
    }

    public static void register() {
        Balm.getEvents().onEvent(WaystoneTeleportEvent.Pre.class, WaystonesCompat::onPreTeleport, EventPriority.Lowest);
    }

    private static void onPreTeleport(WaystoneTeleportEvent.Pre event) {
        Replacement replacement;
        try {
            replacement = replaceExperienceCost(event.getRequirements());
        } catch (ArithmeticException exception) {
            sendCostTooLarge(event);
            event.setCanceled(true);
            return;
        }

        if (replacement.costCents() <= 0L) {
            return;
        }

        event.setRequirements(replacement.requirement());

        Entity entity = event.getContext().getEntity();
        if (entity instanceof ServerPlayer player && !player.getAbilities().instabuild && !hasEnoughMoney(player, replacement.costCents())) {
            player.sendSystemMessage(Component.translatable(
                "message.ducurrency.waystones.no_money",
                MoneyFormat.currency(replacement.costCents()),
                MoneyFormat.currency(CurrencySavedData.get(player.server).getBalance(player.getUUID()))
            ));
            event.setCanceled(true);
        }
    }

    private static Replacement replaceExperienceCost(WarpRequirement requirement) {
        List<WarpRequirement> preservedRequirements = new ArrayList<>();
        long costCents = collectExperienceCost(requirement, preservedRequirements);

        if (costCents > 0L) {
            preservedRequirements.add(0, new DuCurrencyWaystoneRequirement(costCents));
        }

        WarpRequirement replacement;
        if (preservedRequirements.isEmpty()) {
            replacement = NoRequirement.INSTANCE;
        } else if (preservedRequirements.size() == 1) {
            replacement = preservedRequirements.get(0);
        } else {
            replacement = new CombinedRequirement(preservedRequirements);
        }

        return new Replacement(replacement, costCents);
    }

    private static long collectExperienceCost(WarpRequirement requirement, List<WarpRequirement> preservedRequirements) {
        if (requirement == null || requirement.isEmpty()) {
            return 0L;
        }

        if (requirement instanceof ExperienceLevelRequirement experienceLevelRequirement) {
            return toCurrencyCents(experienceLevelRequirement.getLevels());
        }

        if (requirement instanceof ExperiencePointsRequirement experiencePointsRequirement) {
            return toCurrencyCents(experiencePointsRequirement.getPoints());
        }

        if (requirement instanceof CombinedRequirement combinedRequirement) {
            long costCents = 0L;
            for (WarpRequirement childRequirement : combinedRequirement.getRequirements()) {
                costCents = Math.addExact(costCents, collectExperienceCost(childRequirement, preservedRequirements));
            }
            return costCents;
        }

        preservedRequirements.add(requirement);
        return 0L;
    }

    private static long toCurrencyCents(int wholeAmount) {
        if (wholeAmount <= 0) {
            return 0L;
        }

        return Math.multiplyExact((long) wholeAmount, 100L);
    }

    private static boolean hasEnoughMoney(ServerPlayer player, long costCents) {
        return CurrencySavedData.get(player.server).getBalance(player.getUUID()) >= costCents;
    }

    private static void sendCostTooLarge(WaystoneTeleportEvent.Pre event) {
        Entity entity = event.getContext().getEntity();
        if (entity instanceof ServerPlayer player) {
            player.sendSystemMessage(Component.translatable("message.ducurrency.waystones.cost_too_large"));
        }
    }

    private record Replacement(WarpRequirement requirement, long costCents) {
    }
}
