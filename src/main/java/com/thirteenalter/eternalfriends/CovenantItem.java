package com.thirteenalter.eternalfriends;

import java.util.UUID;
import net.minecraft.core.BlockPos;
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
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;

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
            if (serverPlayer.isShiftKeyDown() && companion.level() == serverLevel && !companion.downed()) {
                BlockPos pos = safeNear(serverLevel, serverPlayer);
                if (pos == null) {
                    serverPlayer.sendSystemMessage(Component.translatable("message.eternalfriends.no_space"));
                } else {
                    companion.getNavigation().stop();
                    companion.setTarget(null);
                    companion.moveTo(pos.getX() + .5, pos.getY(), pos.getZ() + .5, serverPlayer.getYRot(), 0);
                    companion.setStay(false);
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

        BlockPos pos = safeNear(serverLevel, serverPlayer);
        if (pos == null) {
            serverPlayer.sendSystemMessage(Component.translatable("message.eternalfriends.no_space"));
            return InteractionResultHolder.fail(held);
        }
        Companion companion = EternalFriends.COMPANION.get().create(serverLevel);
        if (companion == null) {
            return InteractionResultHolder.fail(held);
        }
        companion.initialize(serverPlayer, serverPlayer.isShiftKeyDown());
        companion.moveTo(pos.getX() + .5, pos.getY(), pos.getZ() + .5, serverPlayer.getYRot(), 0);
        if (!ledger.reserve(owner, companion.getUUID())) {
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

    static BlockPos safeNear(ServerLevel level, ServerPlayer player) {
        BlockPos base = player.blockPosition();
        for (int dy = -1; dy <= 1; dy++) {
            for (int dx = -2; dx <= 2; dx++) {
                for (int dz = -2; dz <= 2; dz++) {
                    if (Math.abs(dx) + Math.abs(dz) < 2) {
                        continue;
                    }
                    BlockPos pos = base.offset(dx, dy, dz);
                    BlockPos above = pos.above();
                    BlockPos below = pos.below();
                    if (!level.hasChunk(SectionPos.blockToSectionCoord(pos.getX()), SectionPos.blockToSectionCoord(pos.getZ()))
                            || !level.getWorldBorder().isWithinBounds(pos)
                            || !level.getBlockState(pos).isAir() || !level.getBlockState(above).isAir()) {
                        continue;
                    }
                    var floor = level.getBlockState(below);
                    if (!floor.isSolidRender(level, below) || floor.is(Blocks.MAGMA_BLOCK)
                            || !level.getFluidState(pos).isEmpty() || !level.getFluidState(above).isEmpty()
                            || !level.getFluidState(below).isEmpty()) {
                        continue;
                    }
                    var bounds = new AABB(pos.getX() + .2, pos.getY(), pos.getZ() + .2,
                            pos.getX() + .8, pos.getY() + 1.8, pos.getZ() + .8);
                    if (level.noCollision(bounds)) {
                        return pos;
                    }
                }
            }
        }
        return null;
    }
}
