package com.thirteenalter.eternalfriends;

import com.mojang.brigadier.Command;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.ResourceLocationArgument;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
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
                .then(Commands.literal("recover").executes(context -> recover(context.getSource().getPlayerOrException())))
                .then(Commands.literal("learn").executes(context -> learn(context.getSource().getPlayerOrException())))
                .then(Commands.literal("survey").executes(context -> survey(context.getSource().getPlayerOrException())))
                .then(Commands.literal("inventory").executes(context -> inventory(context.getSource().getPlayerOrException())))
                .then(Commands.literal("home").executes(context -> home(context.getSource().getPlayerOrException()))
                        .then(Commands.literal("set").executes(context -> setHome(context.getSource().getPlayerOrException())))
                        .then(Commands.literal("recall").executes(context -> recallHome(context.getSource().getPlayerOrException()))))
                .then(Commands.literal("worksite")
                        .then(Commands.literal("set").executes(context -> setWorksite(context.getSource().getPlayerOrException())))
                        .then(Commands.literal("check").executes(context -> checkWorksite(context.getSource().getPlayerOrException()))))
                .then(Commands.literal("expedition").executes(context -> expedition(context.getSource().getPlayerOrException()))
                        .then(Commands.literal("scout").executes(context -> startScout(context.getSource().getPlayerOrException())))
                        .then(Commands.literal("cancel").executes(context -> cancelScout(context.getSource().getPlayerOrException()))))
                .then(Commands.literal("journal").executes(context -> showJournal(context.getSource().getPlayerOrException()))
                        .then(Commands.argument("sample", ResourceLocationArgument.id()).executes(context ->
                                showObservation(context.getSource().getPlayerOrException(), ResourceLocationArgument.getId(context, "sample"))))));
    }

    private static int expedition(ServerPlayer player) {
        Companion companion = loadedCompanion(player);
        if (companion == null) {
            return 0;
        }
        player.sendSystemMessage(companion.scoutStatus());
        return companion.hasScout() ? Command.SINGLE_SUCCESS : 0;
    }

    private static int startScout(ServerPlayer player) {
        Companion companion = loadedCompanion(player);
        if (companion == null) {
            return 0;
        }
        if (!companion.startScout(player)) {
            player.sendSystemMessage(Component.translatable(companion.hasScout() ? "message.eternalfriends.scout_busy"
                    : "message.eternalfriends.scout_start_failed"));
            return 0;
        }
        player.sendSystemMessage(companion.scoutStatus());
        return Command.SINGLE_SUCCESS;
    }

    private static int cancelScout(ServerPlayer player) {
        Companion companion = loadedCompanion(player);
        if (companion == null || !companion.cancelScout(player)) {
            return 0;
        }
        return Command.SINGLE_SUCCESS;
    }

    private static int setWorksite(ServerPlayer player) {
        Companion companion = loadedCompanion(player);
        if (companion == null) {
            return 0;
        }
        if (!companion.setWorksite(player)) {
            player.sendSystemMessage(Component.translatable("message.eternalfriends.worksite_set_failed"));
            return 0;
        }
        var position = player.blockPosition();
        player.sendSystemMessage(Component.translatable("message.eternalfriends.worksite_set", position.getX(),
                position.getY(), position.getZ()));
        return Command.SINGLE_SUCCESS;
    }

    private static int checkWorksite(ServerPlayer player) {
        Companion companion = loadedCompanion(player);
        if (companion == null) {
            return 0;
        }
        var position = ResourceJournal.visibleBlock(player);
        if (position == null) {
            player.sendSystemMessage(Component.translatable("message.eternalfriends.survey_source"));
            return 0;
        }
        var decision = ExpeditionProtection.check(player, companion, position);
        player.sendSystemMessage(decision.message());
        return decision == ExpeditionProtection.Decision.ALLOWED ? Command.SINGLE_SUCCESS : 0;
    }

    private static int home(ServerPlayer player) {
        Companion companion = loadedCompanion(player);
        if (companion == null) {
            return 0;
        }
        displayHome(player, companion.home());
        return companion.home() != null ? Command.SINGLE_SUCCESS : 0;
    }

    private static int setHome(ServerPlayer player) {
        Companion companion = loadedCompanion(player);
        if (companion == null) {
            return 0;
        }
        if (!companion.setHome(player)) {
            player.sendSystemMessage(Component.translatable("message.eternalfriends.home_set_failed"));
            return 0;
        }
        displayHome(player, companion.home());
        return Command.SINGLE_SUCCESS;
    }

    private static int recallHome(ServerPlayer player) {
        Companion companion = loadedCompanion(player);
        if (companion == null) {
            return 0;
        }
        if (!companion.recallHome(player)) {
            player.sendSystemMessage(Component.translatable("message.eternalfriends.home_recall_failed"));
            return 0;
        }
        player.sendSystemMessage(Component.translatable("message.eternalfriends.home_recalled"));
        return Command.SINGLE_SUCCESS;
    }

    private static void displayHome(ServerPlayer player, GlobalPos home) {
        if (home == null) {
            player.sendSystemMessage(Component.translatable("message.eternalfriends.home_missing"));
        } else {
            var pos = home.pos();
            player.sendSystemMessage(Component.translatable("message.eternalfriends.home", pos.getX(), pos.getY(),
                    pos.getZ(), home.dimension().location().toString()));
        }
    }

    private static int learn(ServerPlayer player) {
        Companion companion = loadedCompanion(player);
        if (companion == null) {
            return 0;
        }
        if (!readyToTeach(player, companion)) {
            return 0;
        }
        Item sample = player.getMainHandItem().getItem();
        ResourceJournal.Profile profile = ResourceJournal.profile(sample);
        if (profile == null || player.isCreative() || player.isSpectator()) {
            player.sendSystemMessage(Component.translatable("message.eternalfriends.learn_sample_required"));
            return 0;
        }
        if (!companion.resourceJournal().learnHeldSample(player)) {
            player.sendSystemMessage(Component.translatable("message.eternalfriends.learn_known", sample.getDescription()));
            return 0;
        }
        Component tool = profile.tool() == Items.AIR ? Component.translatable("message.eternalfriends.journal_hand")
                : profile.tool().getDescription();
        Component risk = Component.translatable(profile.highRisk() ? "message.eternalfriends.journal_high_risk"
                : "message.eternalfriends.journal_standard_risk");
        player.sendSystemMessage(Component.translatable("message.eternalfriends.learned", sample.getDescription(),
                profile.sourceLabel(), tool, risk));
        return Command.SINGLE_SUCCESS;
    }

    private static int survey(ServerPlayer player) {
        Companion companion = loadedCompanion(player);
        if (companion == null || !readyToTeach(player, companion)) {
            return 0;
        }
        var journal = companion.resourceJournal();
        ResourceJournal.SurveyResult result = journal.survey(player);
        Component feedback = switch (result) {
            case RECORDED -> journal.observationSummary(player.getMainHandItem().getItem());
            case ALREADY_RECORDED -> Component.translatable("message.eternalfriends.survey_known");
            case SAMPLE_UNKNOWN -> Component.translatable("message.eternalfriends.survey_sample");
            case SOURCE_NOT_VISIBLE -> Component.translatable("message.eternalfriends.survey_source");
        };
        player.sendSystemMessage(feedback);
        return result == ResourceJournal.SurveyResult.RECORDED ? Command.SINGLE_SUCCESS : 0;
    }

    private static boolean readyToTeach(ServerPlayer player, Companion companion) {
        if (!companion.canInteract(player) || companion.downed() || player.distanceToSqr(companion) > 36) {
            player.sendSystemMessage(Component.translatable("message.eternalfriends.learn_nearby"));
            return false;
        }
        return true;
    }

    private static int showJournal(ServerPlayer player) {
        Companion companion = loadedCompanion(player);
        if (companion == null) {
            return 0;
        }
        player.sendSystemMessage(companion.resourceJournal().summary());
        return Command.SINGLE_SUCCESS;
    }

    private static int showObservation(ServerPlayer player, ResourceLocation sample) {
        Companion companion = loadedCompanion(player);
        if (companion == null) {
            return 0;
        }
        Component description = BuiltInRegistries.ITEM.getOptional(sample)
                .map(companion.resourceJournal()::observationSummary)
                .orElse(Component.translatable("message.eternalfriends.journal_no_observations"));
        player.sendSystemMessage(description);
        return Command.SINGLE_SUCCESS;
    }

    private static int inventory(ServerPlayer player) {
        Companion companion = loadedCompanion(player);
        if (companion == null) {
            return 0;
        }
        if (!CompanionInventoryMenu.canAccess(player, companion)) {
            player.sendSystemMessage(Component.translatable("message.eternalfriends.inventory_nearby"));
            return 0;
        }
        var storage = player.getData(EternalFriends.COMPANION_STORAGE).forCompanion(companion);
        if (storage == null) {
            player.sendSystemMessage(Component.translatable("message.eternalfriends.inventory_locked"));
            return 0;
        }
        var menuType = storage.getContainerSize() == CompanionStorage.BASE_SIZE
                ? EternalFriends.SMALL_PACK.get() : EternalFriends.LARGE_PACK.get();
        var provider = new SimpleMenuProvider((id, inventory, viewer) ->
                new CompanionInventoryMenu(menuType, id, inventory, storage, companion),
                Component.translatable("container.eternalfriends.companion_pack"));
        return player.openMenu(provider).isPresent() ? Command.SINGLE_SUCCESS : 0;
    }

    private static Companion loadedCompanion(ServerPlayer player) {
        CovenantData data = CovenantData.get(player.server);
        if (!data.available()) {
            reportUnavailable(player);
            return null;
        }
        Companion companion = data.loaded(player.server, player.getUUID());
        if (companion == null) {
            player.sendSystemMessage(Component.translatable("message.eternalfriends.unloaded"));
        }
        return companion;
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
