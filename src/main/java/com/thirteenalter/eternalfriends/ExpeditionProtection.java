package com.thirteenalter.eternalfriends;

import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.common.NeoForge;

public final class ExpeditionProtection {
    public enum Operation { MINING, WOODCUTTING, FARMING }

    enum Decision {
        ALLOWED("message.eternalfriends.worksite_allowed"),
        OWNER_UNAVAILABLE("message.eternalfriends.worksite_owner_unavailable"),
        REQUIRED("message.eternalfriends.worksite_required"),
        OUTSIDE("message.eternalfriends.worksite_outside"),
        PROTECTED("message.eternalfriends.worksite_protected"),
        UNLOADED("message.eternalfriends.worksite_unloaded"),
        UNLEARNED("message.eternalfriends.worksite_unlearned"),
        DISABLED("message.eternalfriends.worksite_disabled"),
        DENIED("message.eternalfriends.worksite_denied"),
        UNVERIFIED("message.eternalfriends.worksite_unverified");

        private final String translation;
        Decision(String translation) { this.translation = translation; }

        Component message() {
            return Component.translatable(translation);
        }
    }

    private static final TagKey<Block> DENIED_BLOCKS = TagKey.create(Registries.BLOCK, EternalFriends.id("expedition_denied"));

    private ExpeditionProtection() {}

    static boolean canSetWorksite(ServerPlayer owner, Companion companion) {
        ServerLevel level = owner.serverLevel();
        BlockPos position = owner.blockPosition();
        GlobalPos home = companion.home();
        return companion.canInteract(owner) && !companion.downed() && !owner.isSpectator()
                && owner.distanceToSqr(companion) <= 36 && home != null && home.dimension().equals(level.dimension())
                && Settings.WORKSITE_DIMENSIONS.get().contains(level.dimension().location().toString())
                && CovenantItem.chunksLoaded(level, position, position, 0) && level.mayInteract(owner, position)
                && !withinRadius(home.pos(), position, Settings.HOME_PROTECTION_RADIUS.get());
    }

    static boolean canScoutAt(ServerLevel level, Companion companion, BlockPos position) {
        GlobalPos worksite = companion.worksite();
        return worksite != null && worksite.dimension().equals(level.dimension())
                && Settings.WORKSITE_DIMENSIONS.get().contains(level.dimension().location().toString())
                && !level.isOutsideBuildHeight(position) && level.getWorldBorder().isWithinBounds(position)
                && withinRadius(worksite.pos(), position, Settings.WORKSITE_RADIUS.get());
    }

    static Decision check(ServerPlayer owner, Companion companion, BlockPos position) {
        if (!companion.canInteract(owner) || companion.downed() || owner.isCreative() || owner.isSpectator()) {
            return Decision.OWNER_UNAVAILABLE;
        }
        ServerLevel level = owner.serverLevel();
        GlobalPos worksite = companion.worksite();
        GlobalPos home = companion.home();
        if (worksite == null || home == null) {
            return Decision.REQUIRED;
        }
        if (!worksite.dimension().equals(level.dimension()) || !home.dimension().equals(level.dimension())
                || !Settings.WORKSITE_DIMENSIONS.get().contains(level.dimension().location().toString())
                || !withinRadius(worksite.pos(), position, Settings.WORKSITE_RADIUS.get())) {
            return Decision.OUTSIDE;
        }
        if (level.isOutsideBuildHeight(position) || !level.mayInteract(owner, position)
                || withinRadius(home.pos(), position, Settings.HOME_PROTECTION_RADIUS.get())) {
            return Decision.PROTECTED;
        }
        if (!CovenantItem.chunksLoaded(level, position, position, 0)) {
            return Decision.UNLOADED;
        }
        BlockState state = level.getBlockState(position);
        if (state.is(DENIED_BLOCKS) || state.hasBlockEntity() || !state.getFluidState().isEmpty()
                || owner.blockActionRestricted(level, position, owner.gameMode.getGameModeForPlayer())) {
            return Decision.PROTECTED;
        }
        if (!companion.resourceJournal().matchesLearnedHeld(owner, state)) {
            return Decision.UNLEARNED;
        }
        Operation operation = operation(state);
        boolean enabled = switch (operation) {
            case MINING -> Settings.ALLOW_MINING.get();
            case WOODCUTTING -> Settings.ALLOW_WOODCUTTING.get();
            case FARMING -> Settings.ALLOW_FARMING.get();
        };
        if (!enabled) {
            return Decision.DISABLED;
        }
        var permission = NeoForge.EVENT_BUS.post(new ExpeditionPermissionEvent(owner, companion, position, state, operation));
        if (permission.isCanceled()) {
            return Decision.DENIED;
        }
        return permission.isVerified() && companion.canInteract(owner) && level.getBlockState(position) == state
                ? Decision.ALLOWED : Decision.UNVERIFIED;
    }

    private static Operation operation(BlockState state) {
        if (state.is(BlockTags.LOGS)) {
            return Operation.WOODCUTTING;
        }
        return state.is(BlockTags.MINEABLE_WITH_PICKAXE) || state.is(BlockTags.MINEABLE_WITH_SHOVEL)
                ? Operation.MINING : Operation.FARMING;
    }

    private static boolean withinRadius(BlockPos center, BlockPos position, int radius) {
        long dx = (long) center.getX() - position.getX();
        long dz = (long) center.getZ() - position.getZ();
        return dx * dx + dz * dz <= (long) radius * radius;
    }
}
