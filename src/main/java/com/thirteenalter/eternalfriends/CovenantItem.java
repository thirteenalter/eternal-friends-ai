package com.thirteenalter.eternalfriends;

import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.level.pathfinder.WalkNodeEvaluator;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public final class CovenantItem extends Item {
    private final boolean seal;

    public CovenantItem(boolean seal, Properties properties) {
        super(properties);
        this.seal = seal;
    }

    static ItemStack bound(Item item, UUID owner, UUID token) {
        var stack = new ItemStack(item);
        var tag = new CompoundTag();
        tag.putUUID("Owner", owner);
        tag.putUUID("Credential", token);
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
        return stack;
    }

    static boolean belongs(ItemStack stack, UUID owner, CovenantData ledger) {
        var data = stack.get(DataComponents.CUSTOM_DATA);
        if (data == null) {
            return false;
        }
        var tag = data.copyTag();
        return tag.hasUUID("Owner") && owner.equals(tag.getUUID("Owner"))
                && tag.hasUUID("Credential") && ledger.authorized(owner, tag.getUUID("Credential"));
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack held = player.getItemInHand(hand);
        if (!(player instanceof ServerPlayer serverPlayer) || !(level instanceof ServerLevel serverLevel)) {
            return InteractionResultHolder.sidedSuccess(held, level.isClientSide);
        }
        UUID owner = serverPlayer.getUUID();
        CovenantData ledger = CovenantData.get(serverPlayer.server);
        if (!ledger.available()) {
            ServerEvents.reportUnavailable(serverPlayer);
            return InteractionResultHolder.fail(held);
        }
        if (!belongs(held, owner, ledger)) {
            serverPlayer.sendSystemMessage(Component.translatable("message.eternalfriends.not_owner"));
            return InteractionResultHolder.fail(held);
        }

        if (ledger.companion(owner) != null) {
            Companion companion = ledger.loaded(serverPlayer.server, owner);
            if (companion == null) {
                serverPlayer.sendSystemMessage(Component.translatable("message.eternalfriends.unloaded"));
                return InteractionResultHolder.fail(held);
            }
            if (serverPlayer.isShiftKeyDown() && companion.level() == serverLevel) {
                BlockPos pos = safeNear(serverLevel, serverPlayer, companion);
                if (pos == null) {
                    serverPlayer.sendSystemMessage(Component.translatable("message.eternalfriends.no_space"));
                } else {
                    companion.cancelScout(serverPlayer);
                    companion.moveToLanding(pos, serverPlayer.getYRot());
                    if (!companion.downed()) {
                        companion.setStay(false);
                    }
                }
            }
            companion.status(serverPlayer);
            if (!seal) {
                serverPlayer.setItemInHand(hand, bound(EternalFriends.SEAL.get(), owner, ledger.credential(owner)));
            }
            return InteractionResultHolder.success(serverPlayer.getItemInHand(hand));
        }
        if (seal) {
            return InteractionResultHolder.fail(held);
        }

        Companion companion = EternalFriends.COMPANION.get().create(serverLevel);
        if (companion == null) {
            return InteractionResultHolder.fail(held);
        }
        BlockPos pos = safeNear(serverLevel, serverPlayer, companion);
        if (pos == null) {
            serverPlayer.sendSystemMessage(Component.translatable("message.eternalfriends.no_space"));
            return InteractionResultHolder.fail(held);
        }
        companion.initialize(serverPlayer, serverPlayer.isShiftKeyDown());
        companion.moveToLanding(pos, serverPlayer.getYRot());
        if (!ledger.reserve(owner, companion.getUUID(), serverLevel.dimension().location())) {
            ServerEvents.reportUnavailable(serverPlayer);
            return InteractionResultHolder.fail(held);
        }
        if (!serverLevel.addFreshEntity(companion)) {
            // A normal rejection never added this entity. For an exception or a crash the
            // reservation stays, because the entity may already be owned by the level.
            if (serverLevel.getEntity(companion.getUUID()) != companion
                    && !ledger.releaseRejectedSpawn(owner, companion.getUUID())) {
                ServerEvents.reportUnavailable(serverPlayer);
            }
            return InteractionResultHolder.fail(held);
        }
        if (serverPlayer.getItemInHand(hand) == held && belongs(held, owner, ledger)) {
            serverPlayer.setItemInHand(hand, bound(EternalFriends.SEAL.get(), owner, ledger.credential(owner)));
            serverPlayer.playNotifySound(EternalFriends.SUMMON.get(), SoundSource.PLAYERS, .8f, 1f);
            serverPlayer.sendSystemMessage(Component.translatable("message.eternalfriends.summoned", companion.getName()));
        }
        return InteractionResultHolder.success(serverPlayer.getItemInHand(hand));
    }

    static @Nullable BlockPos safeNear(ServerLevel level, ServerPlayer player, Companion companion) {
        if (!player.isAlive()) {
            return null;
        }
        BlockPos base = player.blockPosition();
        for (int dy = -1; dy <= 1; dy++) {
            for (int dx = -2; dx <= 2; dx++) {
                for (int dz = -2; dz <= 2; dz++) {
                    if (Math.abs(dx) + Math.abs(dz) < 2) {
                        continue;
                    }
                    BlockPos pos = base.offset(dx, dy, dz);
                    if (canLand(level, companion, pos)) {
                        return pos;
                    }
                }
            }
        }
        return null;
    }

    static boolean canLand(ServerLevel level, Companion companion, BlockPos pos) {
        Vec3 offset = Vec3.atBottomCenterOf(pos).subtract(companion.position());
        AABB bounds = companion.getBoundingBox().move(offset);
        BlockPos min = BlockPos.containing(bounds.minX, bounds.minY, bounds.minZ);
        BlockPos max = BlockPos.containing(Math.nextDown(bounds.maxX), Math.nextDown(bounds.maxY), Math.nextDown(bounds.maxZ));
        if (level.isOutsideBuildHeight(min.below()) || level.isOutsideBuildHeight(max)
                || !level.getWorldBorder().isWithinBounds(bounds) || !chunksLoaded(level, min, max, 1)) {
            return false;
        }
        for (BlockPos cell : BlockPos.betweenClosed(min, max)) {
            if (!level.getBlockState(cell).isAir() || !level.getFluidState(cell).isEmpty()) {
                return false;
            }
            if (cell.getY() == min.getY()) {
                BlockPos floor = cell.below();
                if (!level.getBlockState(floor).isFaceSturdy(level, floor, Direction.UP)
                        || !level.getFluidState(floor).isEmpty()
                        || WalkNodeEvaluator.getPathTypeStatic(companion, cell) != PathType.WALKABLE) {
                    return false;
                }
            }
        }
        return level.noCollision(companion, bounds);
    }

    static boolean chunksLoaded(ServerLevel level, BlockPos min, BlockPos max, int margin) {
        // Landing callers include adjacent blocks used in path-type checks.
        int maxChunkX = SectionPos.blockToSectionCoord(max.getX() + margin);
        int maxChunkZ = SectionPos.blockToSectionCoord(max.getZ() + margin);
        for (int x = SectionPos.blockToSectionCoord(min.getX() - margin); x <= maxChunkX; x++) {
            for (int z = SectionPos.blockToSectionCoord(min.getZ() - margin); z <= maxChunkZ; z++) {
                if (level.getChunkSource().getChunkNow(x, z) == null) {
                    return false;
                }
            }
        }
        return true;
    }
}
