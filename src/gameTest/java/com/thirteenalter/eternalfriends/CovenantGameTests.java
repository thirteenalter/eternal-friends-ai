package com.thirteenalter.eternalfriends;

import com.mojang.authlib.GameProfile;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import io.netty.channel.embedded.EmbeddedChannel;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Consumer;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.portal.DimensionTransition;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(EternalFriends.ID)
@PrefixGameTestTemplate(false)
public final class CovenantGameTests {
    @GameTest(template = "covenant_test")
    public static void rejectsSummonWhenTheOnlyLandingIsHazardous(GameTestHelper helper) {
        for (int x = 1; x <= 5; x++) {
            for (int z = 1; z <= 5; z++) {
                helper.setBlock(x, 0, z, Blocks.MAGMA_BLOCK);
                helper.setBlock(x, 1, z, Blocks.AIR);
                helper.setBlock(x, 2, z, Blocks.AIR);
                helper.setBlock(x, 3, z, Blocks.AIR);
            }
        }
        helper.setBlock(1, 0, 1, Blocks.STONE);
        helper.setBlock(1, 1, 2, Blocks.LAVA);

        ServerPlayer owner = newPlayer(helper, "landing_owner");
        login(owner);
        CovenantData data = CovenantData.get(helper.getLevel().getServer());

        InteractionResult result = useLetter(owner);
        Companion spawned = data.loaded(helper.getLevel().getServer(), owner.getUUID());
        helper.assertTrue(result == InteractionResult.FAIL, "Summon accepted a hazardous landing at "
                + (spawned == null ? "unknown position" : spawned.blockPosition()));
        helper.assertTrue(data.companion(owner.getUUID()) == null, "Rejected landing reserved a companion");
        helper.assertTrue(owner.getMainHandItem().is(EternalFriends.LETTER.get()), "Rejected landing consumed the letter");
        helper.succeed();
    }

    @GameTest(template = "covenant_test")
    public static void rejectsStolenAndReplayedCovenants(GameTestHelper helper) throws CommandSyntaxException {
        ServerPlayer owner = newPlayer(helper, "covenant_owner");
        ServerPlayer other = newPlayer(helper, "covenant_other");
        CovenantData data = CovenantData.get(helper.getLevel().getServer());

        for (int slot = 0; slot < other.getInventory().items.size(); slot++) {
            other.getInventory().setItem(slot, new ItemStack(Items.COBBLESTONE, 64));
        }
        login(other);
        helper.assertTrue(data.credential(other.getUUID()) == null, "Full inventory must not register a credential");
        helper.assertValueEqual(recover(other), 0, "Full inventory recovery result");
        other.getInventory().clearContent();
        login(other);
        login(owner);
        UUID token = data.credential(owner.getUUID());
        login(owner);
        helper.assertValueEqual(data.credential(owner.getUUID()), token, "Relog credential");
        helper.assertTrue(owner.getInventory().getItem(1).isEmpty(), "Second login issued another letter");

        ItemStack firstLetter = owner.getMainHandItem().copy();
        ItemStack otherLetter = other.getMainHandItem().copy();
        other.setItemInHand(InteractionHand.MAIN_HAND, firstLetter.copy());
        helper.assertTrue(useLetter(other) == InteractionResult.FAIL, "A stolen letter was accepted");
        helper.assertTrue(data.companion(other.getUUID()) == null, "Thief acquired a companion");
        other.setItemInHand(InteractionHand.MAIN_HAND, otherLetter);

        Consumer<EntityJoinLevelEvent> rejectOwnerCompanion = event -> {
            if (event.getEntity() instanceof Companion companion && owner.getUUID().equals(companion.ownerId())) {
                event.setCanceled(true);
            }
        };
        NeoForge.EVENT_BUS.addListener(rejectOwnerCompanion);
        try {
            helper.assertTrue(useLetter(owner) == InteractionResult.FAIL, "Canceled spawn succeeded");
        } finally {
            NeoForge.EVENT_BUS.unregister(rejectOwnerCompanion);
        }
        helper.assertTrue(data.companion(owner.getUUID()) == null, "Canceled spawn left a reservation");
        helper.assertTrue(CovenantItem.belongs(owner.getMainHandItem(), owner.getUUID(), data),
                "Canceled spawn revoked the player's letter");

        helper.assertTrue(useLetter(owner).consumesAction(), "Owner could not retry the summon");
        UUID companionId = data.companion(owner.getUUID());
        helper.assertTrue(companionId != null, "Successful summon did not bind");
        helper.assertTrue(owner.getMainHandItem().is(EternalFriends.SEAL.get()), "Summon did not replace letter with seal");
        helper.assertTrue(useLetter(other).consumesAction(), "Second owner could not summon");
        helper.assertTrue(!companionId.equals(data.companion(other.getUUID())), "Owners share a companion");
        Companion companion = data.loaded(helper.getLevel().getServer(), owner.getUUID());
        helper.assertTrue(companion != null, "Owner's entity not loaded");
        helper.assertTrue(companion.mobInteract(other, InteractionHand.MAIN_HAND) == InteractionResult.PASS,
                "Another owner controlled the companion directly");
        Component name = companion.getName();
        ItemStack otherSeal = other.getMainHandItem();
        ItemStack nameTag = new ItemStack(Items.NAME_TAG);
        nameTag.set(DataComponents.CUSTOM_NAME, Component.literal("Intruder's name"));
        other.setItemInHand(InteractionHand.MAIN_HAND, nameTag);
        helper.assertTrue(other.interactOn(companion, InteractionHand.MAIN_HAND) == InteractionResult.FAIL
                        && companion.getName().equals(name) && nameTag.getCount() == 1,
                "A non-owner changed the companion's name through vanilla interaction");
        other.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.LEAD));
        helper.assertTrue(other.interactOn(companion, InteractionHand.MAIN_HAND) == InteractionResult.FAIL
                        && !companion.isLeashed(), "A non-owner leashed the companion");
        other.setItemInHand(InteractionHand.MAIN_HAND, otherSeal);
        owner.setItemInHand(InteractionHand.MAIN_HAND, firstLetter.copy());
        helper.assertTrue(useLetter(owner).consumesAction(), "The owner's existing letter did not convert");
        helper.assertTrue(data.loaded(helper.getLevel().getServer(), owner.getUUID()) == companion,
                "A repeated summon replaced the original companion");
        helper.assertValueEqual(recover(owner), 0, "Recover while already holding the seal");

        owner.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        helper.assertValueEqual(recover(owner), 1, "Lost seal recovery");
        helper.assertTrue(!data.authorized(owner.getUUID(), token), "Old token still valid after rotation");
        helper.assertTrue(other.getMainHandItem().is(EternalFriends.SEAL.get()), "Rotation changed the other owner's item");
        owner.setItemInHand(InteractionHand.MAIN_HAND, firstLetter);
        helper.assertTrue(useLetter(owner) == InteractionResult.FAIL, "Replayed letter was accepted");
        helper.assertValueEqual(data.companion(owner.getUUID()), companionId, "Companion after credential rotation");
        helper.succeed();
    }

    @GameTest(template = "covenant_test", timeoutTicks = 20)
    public static void preservesDownedIdentityWithoutRespawningMissingEntity(GameTestHelper helper) {
        ServerPlayer owner = newPlayer(helper, "downed_owner");
        login(owner);
        ItemStack letter = owner.getMainHandItem().copy();
        helper.assertTrue(useLetter(owner).consumesAction(), "Initial summon failed");
        var level = helper.getLevel();
        CovenantData data = CovenantData.get(level.getServer());
        Companion original = data.loaded(level.getServer(), owner.getUUID());
        helper.assertTrue(original != null, "Canonical companion missing");
        original.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.IRON_SWORD));
        helper.assertTrue(!original.hurt(level.damageSources().playerAttack(owner), 1000), "Player damage was accepted");
        var arrow = EntityType.ARROW.create(level);
        helper.assertTrue(arrow != null, "Could not create the owner's arrow");
        arrow.setOwner(owner);
        helper.assertTrue(!original.hurt(level.damageSources().arrow(arrow, null), 5)
                        && original.getHealth() == original.getMaxHealth(),
                "A projectile without a causing entity bypassed its owner check");
        Consumer<LivingIncomingDamageEvent> cancelDamage = event -> {
            if (event.getEntity() == original) {
                event.setCanceled(true);
            }
        };
        NeoForge.EVENT_BUS.addListener(cancelDamage);
        try {
            original.hurt(level.damageSources().generic(), 1000);
            helper.assertTrue(!original.downed() && original.getHealth() == original.getMaxHealth(),
                    "Canceled damage changed health or recovery");
        } finally {
            NeoForge.EVENT_BUS.unregister(cancelDamage);
        }
        original.hurt(level.damageSources().generic(), 1000);
        helper.assertTrue(original.downed() && original.getHealth() == 1, "Fatal damage did not collapse companion");
        helper.assertTrue(!original.hurt(level.damageSources().generic(), 1000), "Downed companion took damage again");
        CompoundTag before = original.saveWithoutId(new CompoundTag());
        original.discard();
        helper.assertTrue(!original.isRemoved() && data.loaded(level.getServer(), owner.getUUID()) == original
                        && original.downed() && original.getMainHandItem().is(Items.IRON_SWORD),
                "An ordinary discard removed the canonical downed companion or its equipment");

        // Exercise a hard removal that bypasses the ordinary discard guard.
        original.setRemoved(Entity.RemovalReason.DISCARDED);
        SoulStatus missingStatus = SoulStatus.capture(owner);
        helper.assertTrue(original.getUUID().equals(missingStatus.companion())
                        && missingStatus.remainingTicks() == SoulStatus.UNAVAILABLE && missingStatus.paused(),
                "An unavailable companion reported a recovery time");

        owner.setItemInHand(InteractionHand.MAIN_HAND, letter);
        helper.assertTrue(useLetter(owner) == InteractionResult.FAIL, "Missing companion was replaced");
        helper.assertValueEqual(data.companion(owner.getUUID()), original.getUUID(), "Missing companion reservation");

        Companion restored = EternalFriends.COMPANION.get().create(level);
        helper.assertTrue(restored != null, "Could not construct entity for NBT reload");
        restored.load(before);
        helper.assertTrue(level.addFreshEntity(restored), "Failed to reload saved companion");
        helper.assertTrue(data.loaded(level.getServer(), owner.getUUID()) == restored, "Reloaded identity did not match");
        helper.assertValueEqual(restored.skin(), original.skin(), "Persisted skin");
        helper.assertValueEqual(restored.getName(), original.getName(), "Persisted name");
        helper.assertTrue(restored.getMainHandItem().is(Items.IRON_SWORD), "Equipment was lost during recovery");
        helper.assertTrue(restored.downed(), "Downed state was lost");
        helper.runAfterDelay(5, () -> {
            CompoundTag after = restored.saveWithoutId(new CompoundTag());
            helper.assertValueEqual(after.getInt("Recovery"), before.getInt("Recovery"), "Offline recovery timer");
            helper.assertValueEqual(after.getLong("Cycle"), before.getLong("Cycle"), "Collapse cycle");
            helper.succeed();
        });
    }

    @GameTest(template = "covenant_test")
    public static void downedCompanionWaitsForVoidRescue(GameTestHelper helper) {
        ServerPlayer owner = newPlayer(helper, "void_owner");
        login(owner);
        helper.assertTrue(useLetter(owner).consumesAction(), "Initial summon failed");
        var level = helper.getLevel();
        CovenantData data = CovenantData.get(level.getServer());
        Companion companion = data.loaded(level.getServer(), owner.getUUID());
        helper.assertTrue(companion != null, "Canonical companion missing");
        companion.hurt(level.damageSources().generic(), 1000);
        helper.assertTrue(companion.downed(), "Fatal hit did not collapse the companion");
        int recoveryTicks = companion.saveWithoutId(new CompoundTag()).getInt("Recovery");

        companion.setPos(companion.getX(), level.getMinBuildHeight() - 24, companion.getZ());
        companion.setDeltaMovement(0, -1, 0);
        helper.runAfterDelay(5, () -> {
            helper.assertTrue(companion.getY() == level.getMinBuildHeight() - 8,
                    "Companion kept falling while its owner was unavailable");
            helper.assertTrue(companion.getDeltaMovement().equals(Vec3.ZERO) && companion.isNoAi(),
                    "Companion kept moving or using AI while waiting for rescue");
            helper.assertTrue(data.loaded(level.getServer(), owner.getUUID()) == companion,
                    "Void rescue changed the companion's identity");
            helper.assertTrue(companion.downed(), "Companion woke in the void");
            helper.assertValueEqual(companion.saveWithoutId(new CompoundTag()).getInt("Recovery"), recoveryTicks,
                    "Recovery ticks while waiting for a safe landing");
            helper.succeed();
        });
    }

    @GameTest(template = "covenant_test")
    @SuppressWarnings("removal") // Minecraft 1.21.1 still provides this connected test player.
    public static void collapseAppliesDarknessOnceWithoutDamagingOwner(GameTestHelper helper) throws CommandSyntaxException {
        ServerPlayer owner = helper.makeMockServerPlayerInLevel();
        try {
            Vec3 position = Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(3, 1, 3)));
            owner.moveTo(position.x, position.y, position.z, 0, 0);
            helper.assertTrue(useLetter(owner).consumesAction(), "Initial summon failed");
            var level = helper.getLevel();
            var server = level.getServer();
            Companion companion = CovenantData.get(server).loaded(server, owner.getUUID());
            helper.assertTrue(companion != null, "Canonical companion missing");
            companion.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.IRON_SWORD));

            float ownerHealth = owner.getHealth();
            server.getCommands().getDispatcher().execute("kill " + companion.getUUID(), server.createCommandSourceStack());
            var darkness = owner.getEffect(MobEffects.DARKNESS);
            helper.assertTrue(companion.downed() && darkness != null && darkness.getDuration() == 100,
                    "Collapse did not apply the default 100 ticks of Darkness");
            helper.assertTrue(owner.getHealth() == ownerHealth, "Collapse damaged the owner");

            owner.removeEffect(MobEffects.DARKNESS);
            companion.hurt(level.damageSources().generic(), 1000);
            companion.load(companion.saveWithoutId(new CompoundTag()));
            helper.assertTrue(!owner.hasEffect(MobEffects.DARKNESS), "Damage or reload replayed Collapse");
            helper.assertTrue(!companion.isRemoved() && companion.getMainHandItem().is(Items.IRON_SWORD)
                            && CovenantData.get(server).loaded(server, owner.getUUID()) == companion,
                    "Kill command removed the bond or dropped its equipment");

            CompoundTag active = companion.saveWithoutId(new CompoundTag());
            active.putInt("Recovery", 0);
            companion.load(active);
            companion.invulnerableTime = 0;
            owner.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 160, 1));
            companion.hurt(level.damageSources().generic(), 1000);
            darkness = owner.getEffect(MobEffects.DARKNESS);
            helper.assertTrue(companion.downed() && darkness != null && darkness.getAmplifier() == 1
                    && darkness.getDuration() == 160, "Collapse replaced stronger external Darkness");

            active = companion.saveWithoutId(new CompoundTag());
            active.putInt("Recovery", 0);
            companion.load(active);
            companion.invulnerableTime = 0;
            owner.removeEffect(MobEffects.DARKNESS);
            int duration = Settings.DARKNESS.get();
            try {
                Settings.DARKNESS.set(0);
                companion.hurt(level.damageSources().genericKill(), Float.MAX_VALUE);
                helper.assertTrue(companion.downed() && !owner.hasEffect(MobEffects.DARKNESS),
                        "Collapse applied Darkness when the server disabled it");
            } finally {
                Settings.DARKNESS.set(duration);
            }
            helper.succeed();
        } finally {
            helper.getLevel().getServer().getPlayerList().remove(owner);
        }
    }

    @GameTest(template = "covenant_test")
    public static void unauthorizedCompanionCannotDropEquipmentThroughDeath(GameTestHelper helper) {
        var level = helper.getLevel();
        Companion orphan = helper.spawn(EternalFriends.COMPANION.get(), 3, 1, 3);
        orphan.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.IRON_SWORD));
        orphan.setDropChance(EquipmentSlot.MAINHAND, 2);
        helper.assertTrue(!orphan.hurt(level.damageSources().generic(), 1000), "An orphan accepted damage");
        orphan.die(level.damageSources().generic());
        orphan.setHealth(0);
        orphan.tick();
        helper.assertTrue(!orphan.isRemoved() && orphan.isAlive() && orphan.getMainHandItem().is(Items.IRON_SWORD),
                "An orphan entered vanilla death or dropped its equipment");
        helper.succeed();
    }

    @GameTest(template = "covenant_test")
    @SuppressWarnings("removal") // Minecraft 1.21.1 still provides this connected test player.
    public static void awardsXpOnlyForConfirmedMeleeKills(GameTestHelper helper) {
        ServerPlayer owner = helper.makeMockServerPlayerInLevel();
        try {
            Vec3 position = Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(3, 1, 3)));
            owner.moveTo(position.x, position.y, position.z, 0, 0);
            helper.assertTrue(useLetter(owner).consumesAction(), "Initial summon failed");
            var server = helper.getLevel().getServer();
            Companion companion = CovenantData.get(server).loaded(server, owner.getUUID());
            helper.assertTrue(companion != null, "Canonical companion missing");

            class OwnedZombie extends Zombie implements OwnableEntity {
                OwnedZombie() {
                    super(EntityType.ZOMBIE, helper.getLevel());
                }

                @Override
                public UUID getOwnerUUID() {
                    return owner.getUUID();
                }
            }
            var pet = new OwnedZombie();
            Vec3 strikePosition = companion.position().add(.6, 0, 0);
            pet.moveTo(strikePosition);
            helper.assertTrue(!companion.canAttack(pet) && !companion.doHurtTarget(pet)
                            && pet.getHealth() == pet.getMaxHealth(), "An owned monster was eligible for friendly fire");

            var savedByEvent = helper.spawn(EntityType.ZOMBIE, 2, 1, 3);
            savedByEvent.moveTo(strikePosition.add(4, 0, 0));
            helper.assertTrue(!companion.doHurtTarget(savedByEvent), "A remote target accepted a melee strike");
            companion.setStay(true);
            helper.assertTrue(!companion.canAttack(savedByEvent), "Stay allowed a target outside melee range");
            savedByEvent.moveTo(strikePosition);
            savedByEvent.setHealth(1);
            Consumer<LivingDeathEvent> cancelDeath = event -> {
                if (event.getEntity() == savedByEvent) {
                    event.setCanceled(true);
                }
            };
            NeoForge.EVENT_BUS.addListener(cancelDeath);
            try {
                helper.assertTrue(companion.doHurtTarget(savedByEvent) && savedByEvent.getHealth() == 0,
                        "The canceled death case did not take lethal damage");
                helper.assertValueEqual(companion.saveWithoutId(new CompoundTag()).getInt("XP"), 0,
                        "A canceled death awarded XP");
            } finally {
                NeoForge.EVENT_BUS.unregister(cancelDeath);
                savedByEvent.discard();
            }

            var killed = helper.spawn(EntityType.ZOMBIE, 2, 1, 3);
            killed.moveTo(strikePosition);
            killed.setHealth(1);
            helper.assertTrue(companion.doHurtTarget(killed), "The follow-up attack failed");
            helper.assertValueEqual(companion.saveWithoutId(new CompoundTag()).getInt("XP"), 15,
                    "A confirmed kill did not award XP");

            var duringCooldown = helper.spawn(EntityType.ZOMBIE, 2, 1, 3);
            duringCooldown.moveTo(strikePosition);
            duringCooldown.setHealth(1);
            helper.assertTrue(companion.doHurtTarget(duringCooldown), "The attack during cooldown failed");
            helper.assertValueEqual(companion.saveWithoutId(new CompoundTag()).getInt("XP"), 15,
                    "A kill during cooldown awarded XP");
            var staleTarget = helper.spawn(EntityType.ZOMBIE, 2, 1, 3);
            staleTarget.moveTo(strikePosition);
            companion.setTarget(staleTarget);
            owner.setHealth(0);
            companion.tick();
            helper.assertTrue(companion.getTarget() == null && !companion.doHurtTarget(staleTarget),
                    "Companion retained a stale target when its owner died");
            owner.setHealth(owner.getMaxHealth());
            helper.succeed();
        } finally {
            helper.getLevel().getServer().getPlayerList().remove(owner);
        }
    }

    @GameTest(template = "covenant_test")
    @SuppressWarnings("removal") // The 1.21.1 helper registers the owner in the real player list.
    public static void recallsDownedCompanionBeforeWakingOnSafeGround(GameTestHelper helper) {
        ServerPlayer owner = helper.makeMockServerPlayerInLevel();
        var level = helper.getLevel();
        try {
            Vec3 position = Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(3, 1, 3)));
            owner.moveTo(position.x, position.y, position.z, 0, 0);
            helper.assertTrue(useLetter(owner).consumesAction(), "Initial summon failed");
            CovenantData data = CovenantData.get(level.getServer());
            Companion companion = data.loaded(level.getServer(), owner.getUUID());
            helper.assertTrue(companion != null, "Canonical companion missing");

            BlockPos unsafePosition = companion.blockPosition();
            level.setBlockAndUpdate(unsafePosition.below(), Blocks.MAGMA_BLOCK.defaultBlockState());
            CompoundTag downed = companion.saveWithoutId(new CompoundTag());
            downed.putInt("Recovery", 1);
            companion.load(downed);
            companion.setDeltaMovement(0, -.05, 0);
            companion.tick();
            helper.assertTrue(companion.onGround() && companion.downed(),
                    "The downed companion must land on magma without waking");
            helper.assertValueEqual(companion.saveWithoutId(new CompoundTag()).getInt("Recovery"), 1,
                    "Last recovery tick on unsafe ground");
            SoulStatus paused = SoulStatus.capture(owner);
            helper.assertTrue(owner.getUUID().equals(paused.owner()) && companion.getUUID().equals(paused.companion())
                            && paused.remainingTicks() == 1 && paused.paused(),
                    "The Soul snapshot did not report the actual paused timer");

            owner.setShiftKeyDown(true);
            var recall = EternalFriends.SEAL.get().use(level, owner, InteractionHand.MAIN_HAND);
            helper.assertTrue(recall.getResult().consumesAction() && !companion.blockPosition().equals(unsafePosition),
                    "The seal did not relocate the downed companion");
            helper.assertTrue(companion.downed(), "Recall skipped recovery");
            companion.setDeltaMovement(0, -.05, 0);
            companion.tick();
            helper.assertTrue(companion.onGround() && !companion.downed() && companion.getHealth() == companion.getMaxHealth(),
                    "The companion did not wake after reaching safe ground");
            helper.assertTrue(data.loaded(level.getServer(), owner.getUUID()) == companion, "Recall replaced the companion");
            SoulStatus recovered = SoulStatus.capture(owner);
            helper.assertTrue(recovered.remainingTicks() == 0 && !recovered.paused(),
                    "The Soul snapshot still reported recovery after waking");
            helper.succeed();
        } finally {
            level.getServer().getPlayerList().remove(owner);
        }
    }

    @GameTest(template = "covenant_test")
    public static void rejectsUnmanagedTransfersWithoutRemovingTheCompanion(GameTestHelper helper) {
        ServerPlayer owner = newPlayer(helper, "portal_owner");
        login(owner);
        helper.assertTrue(useLetter(owner).consumesAction(), "Initial summon failed");
        var server = helper.getLevel().getServer();
        var ledger = CovenantData.get(server);
        Companion companion = ledger.loaded(server, owner.getUUID());
        helper.assertTrue(companion != null, "Canonical companion missing");
        companion.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.IRON_SWORD));

        var nether = server.getLevel(Level.NETHER);
        helper.assertTrue(nether != null, "Nether unavailable in GameTest server");
        Vec3 before = companion.position();
        var transition = new DimensionTransition(nether, before, Vec3.ZERO, 0, 0, DimensionTransition.DO_NOTHING);
        helper.assertTrue(!companion.canUsePortal(false) && companion.changeDimension(transition) == null,
                "The companion accepted a vanilla portal transition");
        helper.assertTrue(!companion.teleportTo(nether, before.x, before.y, before.z, Set.of(), 0, 0),
                "Cross-dimension command teleport was accepted");
        helper.assertTrue(!companion.isRemoved() && companion.level() == helper.getLevel()
                        && companion.position().equals(before) && ledger.loaded(server, owner.getUUID()) == companion
                        && companion.getMainHandItem().is(Items.IRON_SWORD)
                        && nether.getEntity(companion.getUUID()) == null,
                "Rejected transfer changed the companion, its inventory or its bond");

        // Track the test entity without adding a chunk ticket in the destination.
        ArmorStand collision = new ArmorStand(nether, .5, 64, .5) {
            @Override
            public boolean isAlwaysTicking() { return true; }
        };
        collision.setUUID(companion.getUUID());
        try {
            helper.assertTrue(nether.addFreshEntity(collision) && nether.getEntity(companion.getUUID()) == collision,
                    "Could not register a UUID collision in the Nether");
            helper.assertTrue(ledger.loaded(server, owner.getUUID()) == null,
                    "A UUID collision in a different dimension retained companion authority");
            helper.assertTrue(!companion.hurt(helper.getLevel().damageSources().generic(), 1000),
                    "A companion with an ambiguous UUID took damage");
        } finally {
            collision.discard();
        }
        helper.assertTrue(ledger.loaded(server, owner.getUUID()) == companion,
                "Removing the conflicting entity did not restore authority to the same companion");
        helper.succeed();
    }

    @GameTest(template = "covenant_test")
    public static void readsLegacyLedgerAndPersistsReservationBeforePublication(GameTestHelper helper) throws IOException {
        Path directory = Files.createTempDirectory("eternalfriends-ledger-test");
        Path file = directory.resolve("ledger.dat");
        try {
            UUID owner = UUID.randomUUID();
            UUID oldToken = UUID.randomUUID();
            UUID newToken = UUID.randomUUID();
            UUID companion = UUID.randomUUID();
            CompoundTag legacy = new CompoundTag();
            CompoundTag credentials = new CompoundTag();
            credentials.putUUID(owner.toString(), oldToken);
            legacy.put("Credentials", credentials);
            legacy.put("Bonds", new CompoundTag());

            CovenantData data = CovenantData.load(file, legacy);
            helper.assertTrue(data.authorized(owner, oldToken), "Legacy owner and credential failed to load");
            helper.assertTrue(data.reserve(owner, companion, Level.OVERWORLD.location()), "Could not persist summon reservation");
            CompoundTag committed = readLedger(file);
            helper.assertValueEqual(committed.getCompound("Dimensions").getString(owner.toString()),
                    Level.OVERWORLD.location().toString(), "Reserved dimension immediately after write");
            CompoundTag v1 = committed.copy();
            v1.putInt("SchemaVersion", 1);
            v1.remove("Dimensions");
            helper.assertValueEqual(CovenantData.load(file, v1).companion(owner), companion,
                    "Version 1 bond did not preserve its UUID");
            CovenantData reloaded = CovenantData.load(file, committed);
            helper.assertValueEqual(reloaded.companion(owner), companion, "Reservation immediately after write");
            helper.assertTrue(!reloaded.reserve(owner, UUID.randomUUID(), Level.NETHER.location()),
                    "Interrupted summon permitted a second UUID");
            helper.assertTrue(!reloaded.releaseRejectedSpawn(owner, UUID.randomUUID()), "Unrelated UUID released reservation");
            helper.assertTrue(reloaded.issue(owner, newToken), "Could not persist credential rotation");
            reloaded = CovenantData.load(file, readLedger(file));
            helper.assertTrue(reloaded.authorized(owner, newToken) && !reloaded.authorized(owner, oldToken),
                    "Credential rotation did not survive reload");
            helper.assertValueEqual(reloaded.companion(owner), companion, "Rotation replaced companion");

            byte[] original = Files.readAllBytes(file);
            CompoundTag corrupt = readLedger(file);
            corrupt.getCompound("Bonds").putUUID("not-an-owner", UUID.randomUUID());
            CovenantData disabled = CovenantData.load(file, corrupt);
            helper.assertTrue(!disabled.available() && !disabled.issue(owner, oldToken), "Corrupt ledger accepted a write");
            CompoundTag unknownVersion = readLedger(file);
            unknownVersion.putInt("SchemaVersion", Integer.MAX_VALUE);
            helper.assertTrue(!CovenantData.load(file, unknownVersion).available(), "Unknown schema was accepted");
            CompoundTag unknownDimension = readLedger(file);
            unknownDimension.getCompound("Dimensions").putString(owner.toString(), "invalid dimension");
            helper.assertTrue(!CovenantData.load(file, unknownDimension).available(), "Malformed dimension was accepted");
            helper.assertTrue(!CovenantData.createIfMissing(file).available(), "Failed read recreated an existing ledger");
            helper.assertTrue(Arrays.equals(original, Files.readAllBytes(file)), "Rejected writes altered the save");

            Files.delete(file);
            CovenantData missing = CovenantData.createIfMissing(file);
            helper.assertTrue(!missing.available() && !missing.issue(owner, oldToken) && Files.notExists(file),
                    "Missing ledger in a previously bound world allowed a new credential");
            Files.write(file, original);
            helper.assertValueEqual(CovenantData.load(file, readLedger(file)).companion(owner), companion,
                    "Restoring the ledger changed its companion UUID");

            CovenantData unwritable = CovenantData.createIfMissing(directory.resolve("missing").resolve("ledger.dat"));
            helper.assertTrue(!unwritable.issue(owner, newToken) && !unwritable.available(), "Write failure left covenant active");
        } finally {
            Files.deleteIfExists(file);
            Files.deleteIfExists(directory.resolve("ledger.dat.bound"));
            Files.deleteIfExists(directory);
        }
        helper.succeed();
    }

    private static CompoundTag readLedger(Path file) throws IOException {
        return NbtIo.readCompressed(file, NbtAccounter.unlimitedHeap()).getCompound("data");
    }

    @GameTest(template = "covenant_test")
    public static void learnsHeldSamplesWithoutConsumingOrAwardingXp(GameTestHelper helper) throws CommandSyntaxException {
        ServerPlayer owner = newPlayer(helper, "sample_owner");
        ServerPlayer other = newPlayer(helper, "sample_other");
        login(owner);
        helper.assertTrue(useLetter(owner).consumesAction(), "Initial summon failed");
        var server = helper.getLevel().getServer();
        Companion companion = CovenantData.get(server).loaded(server, owner.getUUID());
        helper.assertTrue(companion != null, "Canonical companion missing");
        var commands = server.getCommands().getDispatcher();

        ItemStack sample = new ItemStack(Items.RAW_IRON, 3);
        other.setItemInHand(InteractionHand.MAIN_HAND, sample.copy());
        helper.assertValueEqual(commands.execute("eternalfriends learn", other.createCommandSourceStack()), 0,
                "Another player taught the owner's companion");
        owner.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.STICK));
        helper.assertValueEqual(commands.execute("eternalfriends learn", owner.createCommandSourceStack()), 0,
                "An unsupported sample was accepted");

        owner.setItemInHand(InteractionHand.MAIN_HAND, sample);
        helper.assertValueEqual(commands.execute("eternalfriends learn", owner.createCommandSourceStack()), 1,
                "The server did not learn the held sample");
        helper.assertTrue(owner.getMainHandItem() == sample && sample.getCount() == 3, "Teaching consumed the sample");
        CompoundTag saved = companion.saveWithoutId(new CompoundTag());
        helper.assertValueEqual(saved.getInt("XP"), 0, "Teaching granted XP without completed work");
        CompoundTag lessons = saved.getCompound("ResourceJournal");
        helper.assertValueEqual(lessons.size(), 1, "An extra resource unlocked");
        helper.assertValueEqual(lessons.getCompound("minecraft:raw_iron").getString("Dimension"),
                helper.getLevel().dimension().location().toString(), "Lesson dimension");
        companion.load(saved);
        helper.assertValueEqual(commands.execute("eternalfriends learn", owner.createCommandSourceStack()), 0,
                "Reload permitted the same sample to be learned again");
        helper.assertValueEqual(companion.saveWithoutId(new CompoundTag()).getCompound("ResourceJournal"), lessons,
                "The journal changed after NBT reload");

        BlockPos ore = helper.absolutePos(new BlockPos(3, 2, 1));
        helper.setBlock(3, 2, 1, Blocks.IRON_ORE);
        helper.setBlock(3, 2, 2, Blocks.STONE);
        owner.lookAt(EntityAnchorArgument.Anchor.EYES, Vec3.atCenterOf(ore));
        helper.assertValueEqual(commands.execute("eternalfriends survey", owner.createCommandSourceStack()), 0,
                "Survey recorded ore through a wall");
        helper.setBlock(3, 2, 2, Blocks.AIR);
        helper.assertValueEqual(commands.execute("eternalfriends survey", owner.createCommandSourceStack()), 1,
                "Survey did not record the visible block");
        CompoundTag observed = companion.saveWithoutId(new CompoundTag());
        var notes = observed.getCompound("ResourceJournal").getCompound("minecraft:raw_iron")
                .getList("Observations", Tag.TAG_COMPOUND);
        helper.assertTrue(notes.size() == 1 && notes.getCompound(0).getLong("Position") == ore.asLong(),
                "The journal did not store the surveyed position");
        companion.load(observed);
        helper.assertValueEqual(commands.execute("eternalfriends survey", owner.createCommandSourceStack()), 0,
                "Reload permitted the same observation to be recorded again");
        helper.assertTrue(helper.getLevel().getBlockState(ore).is(Blocks.IRON_ORE) && sample.getCount() == 3,
                "Survey changed the source block or sample stack");
        helper.succeed();
    }

    @GameTest(template = "covenant_test")
    @SuppressWarnings("removal") // Minecraft 1.21.1 still provides this connected test player.
    public static void companionPackTransfersConserveItemsInOnePlayerSave(GameTestHelper helper) throws CommandSyntaxException {
        ServerPlayer owner = helper.makeMockServerPlayerInLevel();
        try {
            Vec3 position = Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(3, 1, 3)));
            owner.moveTo(position.x, position.y, position.z, 0, 0);
            helper.assertTrue(useLetter(owner).consumesAction(), "Initial summon failed");
            var server = helper.getLevel().getServer();
            Companion companion = CovenantData.get(server).loaded(server, owner.getUUID());
            helper.assertTrue(companion != null, "Canonical companion missing");
            ServerPlayer other = newPlayer(helper, "pack_other");
            var dispatcher = server.getCommands().getDispatcher();
            helper.assertValueEqual(dispatcher.execute("eternalfriends inventory", other.createCommandSourceStack()), 0,
                    "Another player opened the owner's pack");
            helper.assertValueEqual(dispatcher.execute("eternalfriends inventory", owner.createCommandSourceStack()), 1,
                    "The owner did not open the pack");
            ChestMenu baseMenu = (ChestMenu) owner.containerMenu;
            helper.assertValueEqual(baseMenu.getContainer().getContainerSize(), 27, "Initial pack capacity");

            owner.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.GOLD_INGOT, 7));
            int hotbarSlot = baseMenu.slots.size() - 9 + owner.getInventory().selected;
            baseMenu.clicked(hotbarSlot, 0, ClickType.QUICK_MOVE, owner);
            baseMenu.clicked(0, 0, ClickType.PICKUP, owner);
            helper.assertTrue(baseMenu.quickMoveStack(other, 0).isEmpty(), "Another player extracted items");
            helper.assertTrue(baseMenu.getCarried().isEmpty() && owner.getInventory().countItem(Items.GOLD_INGOT) == 0
                            && baseMenu.getContainer().countItem(Items.GOLD_INGOT) == 7,
                    "Transfer duplicated the item or put it on the cursor");

            var reloaded = new FakePlayer(helper.getLevel(), owner.getGameProfile());
            reloaded.load(owner.saveWithoutId(new CompoundTag()));
            var restoredPack = reloaded.getData(EternalFriends.COMPANION_STORAGE).forCompanion(companion);
            helper.assertTrue(restoredPack != null && restoredPack.countItem(Items.GOLD_INGOT) == 7
                            && reloaded.getInventory().countItem(Items.GOLD_INGOT) == 0,
                    "Player save and reload did not conserve the transferred items");

            CompoundTag highLevel = companion.saveWithoutId(new CompoundTag());
            highLevel.putInt("Level", CompanionStorage.EXPANSION_LEVEL);
            companion.load(highLevel);
            helper.assertValueEqual(dispatcher.execute("eternalfriends inventory", owner.createCommandSourceStack()), 1,
                    "The owner did not reopen the expanded pack");
            ChestMenu expanded = (ChestMenu) owner.containerMenu;
            helper.assertTrue(!baseMenu.stillValid(owner) && expanded.getContainer().getContainerSize() == 54
                            && expanded.getContainer().countItem(Items.GOLD_INGOT) == 7,
                    "Expansion lost items or left a stale menu active");

            for (int slot = 0; slot < owner.getInventory().items.size(); slot++) {
                owner.getInventory().setItem(slot, new ItemStack(Items.COBBLESTONE, 64));
            }
            expanded.clicked(0, 0, ClickType.QUICK_MOVE, owner);
            helper.assertValueEqual(expanded.getContainer().countItem(Items.GOLD_INGOT), 7, "Full inventory remainder");
            owner.getInventory().setItem(0, ItemStack.EMPTY);
            expanded.clicked(0, 0, ClickType.QUICK_MOVE, owner);
            helper.assertTrue(expanded.getContainer().countItem(Items.GOLD_INGOT) == 0
                            && owner.getInventory().countItem(Items.GOLD_INGOT) == 7,
                    "Retrieval did not conserve the item count");
            helper.succeed();
        } finally {
            owner.closeContainer();
            helper.getLevel().getServer().getPlayerList().remove(owner);
        }
    }

    private static ServerPlayer newPlayer(GameTestHelper helper, String name) {
        var player = new FakePlayer(helper.getLevel(), new GameProfile(UUID.randomUUID(), name));
        Vec3 position = Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(3, 1, 3)));
        player.moveTo(position.x, position.y, position.z, 0, 0);
        return player;
    }

    @GameTest(template = "covenant_test")
    public static void recallsToPersistedHomeOnlyWithSafeGround(GameTestHelper helper) throws CommandSyntaxException {
        ServerPlayer owner = newPlayer(helper, "home_owner");
        ServerPlayer other = newPlayer(helper, "home_other");
        login(owner);
        helper.assertTrue(useLetter(owner).consumesAction(), "Initial summon failed");
        var level = helper.getLevel();
        var server = level.getServer();
        Companion companion = CovenantData.get(server).loaded(server, owner.getUUID());
        helper.assertTrue(companion != null, "Canonical companion missing");
        var commands = server.getCommands().getDispatcher();
        helper.assertValueEqual(commands.execute("eternalfriends home set", other.createCommandSourceStack()), 0,
                "A non-owner set the companion's home");
        helper.assertValueEqual(commands.execute("eternalfriends home set", owner.createCommandSourceStack()), 1,
                "The owner could not set a home");
        var home = companion.home();
        helper.assertTrue(home != null, "Companion did not record a home");
        companion.load(companion.saveWithoutId(new CompoundTag()));
        helper.assertValueEqual(companion.home(), home, "Home after NBT reload");

        Vec3 away = Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(4, 1, 4)));
        companion.moveTo(away);
        BlockPos floor = home.pos().below();
        var oldFloor = level.getBlockState(floor);
        level.setBlockAndUpdate(floor, Blocks.MAGMA_BLOCK.defaultBlockState());
        helper.assertValueEqual(commands.execute("eternalfriends home recall", owner.createCommandSourceStack()), 0,
                "Recall accepted an unsafe home");
        helper.assertValueEqual(companion.position(), away, "Unsafe home recall moved the companion");
        level.setBlockAndUpdate(floor, oldFloor);
        helper.assertValueEqual(commands.execute("eternalfriends home recall", owner.createCommandSourceStack()), 1,
                "Recall failed after restoring safe ground");
        helper.assertTrue(companion.blockPosition().equals(home.pos()) && companion.saveWithoutId(new CompoundTag()).getBoolean("Stay"),
                "The same companion did not return home and stay in place");
        helper.succeed();
    }

    @GameTest(template = "covenant_test")
    public static void expeditionPreviewDeniesProtectedAndUnverifiedSources(GameTestHelper helper) throws CommandSyntaxException {
        ServerPlayer owner = newPlayer(helper, "worksite_owner");
        login(owner);
        helper.assertTrue(useLetter(owner).consumesAction(), "Initial summon failed");
        var level = helper.getLevel();
        var server = level.getServer();
        Companion companion = CovenantData.get(server).loaded(server, owner.getUUID());
        helper.assertTrue(companion != null && companion.setHome(owner), "Could not set a home");
        BlockPos source = helper.absolutePos(new BlockPos(4, 1, 3));
        level.setBlockAndUpdate(source, Blocks.IRON_ORE.defaultBlockState());
        ItemStack sample = new ItemStack(Items.RAW_IRON, 3);
        owner.setItemInHand(InteractionHand.MAIN_HAND, sample);
        var commands = server.getCommands().getDispatcher();
        helper.assertValueEqual(commands.execute("eternalfriends learn", owner.createCommandSourceStack()), 1, "Teach ore");

        int radius = Settings.HOME_PROTECTION_RADIUS.get();
        boolean allowMining = Settings.ALLOW_MINING.get();
        try {
            Settings.HOME_PROTECTION_RADIUS.set(1);
            helper.assertValueEqual(commands.execute("eternalfriends worksite set", owner.createCommandSourceStack()), 1,
                    "Owner could not set a worksite outside home protection");
            var worksite = companion.worksite();
            companion.load(companion.saveWithoutId(new CompoundTag()));
            helper.assertValueEqual(companion.worksite(), worksite, "Worksite after NBT reload");
            helper.assertValueEqual(ExpeditionProtection.check(owner, companion, companion.home().pos()),
                    ExpeditionProtection.Decision.PROTECTED, "Home protection decision");
            Settings.ALLOW_MINING.set(false);
            helper.assertValueEqual(ExpeditionProtection.check(owner, companion, source), ExpeditionProtection.Decision.DISABLED,
                    "Mining without server opt-in");
            Settings.ALLOW_MINING.set(true);
            helper.assertValueEqual(ExpeditionProtection.check(owner, companion, source), ExpeditionProtection.Decision.UNVERIFIED,
                    "Missing claim and origin verification");

            AtomicBoolean veto = new AtomicBoolean(true);
            Consumer<ExpeditionPermissionEvent> provider = event -> {
                if (event.owner() == owner && event.position().equals(source)) {
                    event.confirmClaimAccess();
                    event.confirmNaturalOrigin();
                    event.setCanceled(veto.get());
                }
            };
            NeoForge.EVENT_BUS.addListener(provider);
            try {
                helper.assertValueEqual(ExpeditionProtection.check(owner, companion, source), ExpeditionProtection.Decision.DENIED,
                        "Protection event veto");
                veto.set(false);
                helper.assertValueEqual(ExpeditionProtection.check(owner, companion, source), ExpeditionProtection.Decision.ALLOWED,
                        "Verified permission preview");
            } finally {
                NeoForge.EVENT_BUS.unregister(provider);
            }
            helper.assertTrue(level.getBlockState(source).is(Blocks.IRON_ORE) && sample.getCount() == 3
                            && companion.saveWithoutId(new CompoundTag()).getInt("XP") == 0,
                    "The permission previews mutated a block, sample or XP");
        } finally {
            Settings.HOME_PROTECTION_RADIUS.set(radius);
            Settings.ALLOW_MINING.set(allowMining);
        }
        helper.succeed();
    }

    @GameTest(template = "covenant_test", timeoutTicks = 240)
    public static void scoutExpeditionWalksAndReportsWithoutGathering(GameTestHelper helper) throws CommandSyntaxException {
        var level = helper.getLevel();
        var server = level.getServer();
        var profile = new GameProfile(UUID.randomUUID(), "scout_owner");
        var cookie = CommonListenerCookie.createInitial(profile, false);
        var owner = new ServerPlayer(server, level, profile, cookie.clientInformation());
        var connection = new Connection(PacketFlow.SERVERBOUND);
        var channel = new EmbeddedChannel(connection);
        server.getPlayerList().placeNewPlayer(connection, owner, cookie);
        Runnable cleanup = () -> {
            server.getPlayerList().remove(owner);
            channel.finishAndReleaseAll();
        };
        boolean scheduled = false;
        try {
            owner.setGameMode(GameType.SURVIVAL);
            owner.moveTo(Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(3, 1, 3))));
            helper.assertTrue(useLetter(owner).consumesAction(), "Initial summon failed");
            Companion companion = CovenantData.get(server).loaded(server, owner.getUUID());
            helper.assertTrue(companion != null && companion.setHome(owner), "Home setup failed");
            int radius = Settings.HOME_PROTECTION_RADIUS.get();
            try {
                Settings.HOME_PROTECTION_RADIUS.set(1);
                helper.assertTrue(companion.setWorksite(owner), "Worksite setup failed");
            } finally {
                Settings.HOME_PROTECTION_RADIUS.set(radius);
            }

            BlockPos source = helper.absolutePos(new BlockPos(3, 2, 1));
            level.setBlockAndUpdate(source, Blocks.IRON_ORE.defaultBlockState());
            ItemStack sample = new ItemStack(Items.RAW_IRON, 3);
            owner.setItemInHand(InteractionHand.MAIN_HAND, sample);
            owner.lookAt(EntityAnchorArgument.Anchor.EYES, Vec3.atCenterOf(source));
            var commands = server.getCommands().getDispatcher();
            helper.assertValueEqual(commands.execute("eternalfriends learn", owner.createCommandSourceStack()), 1, "Teach ore");
            helper.assertValueEqual(commands.execute("eternalfriends survey", owner.createCommandSourceStack()), 1, "Survey ore");
            owner.moveTo(Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(4, 1, 4))));
            Vec3 startingPosition = companion.position();
            var target = companion.resourceJournal().scoutTarget(owner);
            helper.assertTrue(target != null && target.source().pos().equals(source), "The surveyed target was unavailable");
            helper.assertTrue(companion.canInteract(owner) && owner.distanceToSqr(companion) <= 36,
                    "The owner was not within command range");
            helper.assertTrue(ExpeditionProtection.canScoutAt(level, companion, source)
                            && ExpeditionProtection.canScoutAt(level, companion, target.vantage()),
                    "The observed source or vantage was outside the worksite");
            helper.assertValueEqual(commands.execute("eternalfriends expedition scout", owner.createCommandSourceStack()), 1,
                    "Scout could not find a safe approach and rendezvous");
            helper.assertValueEqual(commands.execute("eternalfriends expedition scout", owner.createCommandSourceStack()), 0,
                    "A second expedition started concurrently");
            companion.load(companion.saveWithoutId(new CompoundTag()));
            helper.assertTrue(companion.hasScout(), "The active scout was lost on NBT reload");

            helper.runAfterDelay(230, () -> {
                cleanup.run();
                helper.fail("Scout did not return with a verified sighting");
            });
            helper.succeedWhen(() -> {
                CompoundTag saved = companion.saveWithoutId(new CompoundTag());
                var reports = saved.getCompound("ResourceJournal").getCompound("minecraft:raw_iron")
                        .getList("ScoutReports", Tag.TAG_COMPOUND);
                helper.assertTrue(!companion.hasScout() && reports.size() == 1
                                && reports.getCompound(0).getString("Result").equals("LOCATED"),
                        "The scout did not report an observed source");
                helper.assertTrue(companion.position().distanceToSqr(startingPosition) > 1,
                        "The scout reported without walking");
                helper.assertTrue(level.getBlockState(source).is(Blocks.IRON_ORE) && sample.getCount() == 3
                                && saved.getInt("XP") == 0, "Scouting altered the source, inventory or XP");
                cleanup.run();
            });
            scheduled = true;
        } finally {
            if (!scheduled) {
                cleanup.run();
            }
        }
    }

    private static void login(ServerPlayer player) {
        NeoForge.EVENT_BUS.post(new PlayerEvent.PlayerLoggedInEvent(player));
    }

    private static int recover(ServerPlayer player) throws CommandSyntaxException {
        return player.server.getCommands().getDispatcher().execute("eternalfriends recover", player.createCommandSourceStack());
    }

    private static InteractionResult useLetter(ServerPlayer player) {
        return EternalFriends.LETTER.get().use(player.level(), player, InteractionHand.MAIN_HAND).getResult();
    }
}
