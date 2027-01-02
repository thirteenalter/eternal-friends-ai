package com.thirteenalter.eternalfriends;

import com.mojang.brigadier.Command;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

public final class ServerEvents {
    private static final int RECOVER_COOLDOWN_TICKS = 20;
    private final Map<ServerPlayer, SoulStatus> lastSoulStatus = new WeakHashMap<>();

    @SubscribeEvent
    public void login(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        CovenantData data = CovenantData.get(player.server);
        if (!data.available()) {
            reportUnavailable(player);
        } else if (data.credential(player.getUUID()) == null) {
            issueToInventory(player, data, EternalFriends.LETTER.get());
        }
    }

    @SubscribeEvent
    public void logout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            lastSoulStatus.remove(player);
        }
    }

    @SubscribeEvent
    public void syncSoulStatus(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.tickCount % 20 != 0
                || player.connection == null || !player.connection.hasChannel(SoulStatus.TYPE)) {
            return;
        }
        SoulStatus status = SoulStatus.capture(player);
        if (!status.equals(lastSoulStatus.put(player, status))) {
            PacketDistributor.sendToPlayer(player, status);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void interact(PlayerInteractEvent.EntityInteract event) {
        if (deniesInteraction(event.getEntity(), event.getTarget())) {
            event.setCancellationResult(InteractionResult.FAIL);
            event.setCanceled(true);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void interactAt(PlayerInteractEvent.EntityInteractSpecific event) {
        if (deniesInteraction(event.getEntity(), event.getTarget())) {
            event.setCancellationResult(InteractionResult.FAIL);
            event.setCanceled(true);
        }
    }

    private static boolean deniesInteraction(Player player, Entity target) {
        // Gate before vanilla item actions such as name tags and leads run.
        return player instanceof ServerPlayer serverPlayer && target instanceof Companion companion
                && !companion.canInteract(serverPlayer);
    }

    @SubscribeEvent
    public void commands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("eternalfriends")
                .then(Commands.literal("recover").executes(context -> recover(context.getSource().getPlayerOrException()))));
    }

    private static int recover(ServerPlayer player) {
        CovenantData data = CovenantData.get(player.server);
        if (!data.available()) {
            reportUnavailable(player);
            return 0;
        }
        UUID owner = player.getUUID();
        Item item = data.companion(owner) == null ? EternalFriends.LETTER.get() : EternalFriends.SEAL.get();
        if (player.getCooldowns().isOnCooldown(item)) {
            return 0;
        }
        for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
            ItemStack stack = player.getInventory().getItem(slot);
            if (stack.is(item) && CovenantItem.belongs(stack, owner, data)) {
                return 0;
            }
        }
        if (!issueToInventory(player, data, item)) {
            return 0;
        }
        player.getCooldowns().addCooldown(item, RECOVER_COOLDOWN_TICKS);
        return Command.SINGLE_SUCCESS;
    }

    private static boolean issueToInventory(ServerPlayer player, CovenantData data, Item item) {
        var inventory = player.getInventory();
        int slot = inventory.getFreeSlot();
        if (slot < 0) {
            player.sendSystemMessage(Component.translatable("message.eternalfriends.inventory_full"));
            return false;
        }
        UUID owner = player.getUUID();
        UUID token = UUID.randomUUID();
        ItemStack stack = CovenantItem.bound(item, owner, token);
        if (!data.issue(owner, token)) {
            reportUnavailable(player);
            return false;
        }
        inventory.setItem(slot, stack);
        inventory.setChanged();
        return true;
    }

    static void reportUnavailable(ServerPlayer player) {
        player.sendSystemMessage(Component.translatable("message.eternalfriends.ledger_unavailable"));
    }
}
