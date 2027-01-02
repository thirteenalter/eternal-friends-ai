package com.thirteenalter.eternalfriends;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.Event;
import net.neoforged.bus.api.ICancellableEvent;

/** A read-only query for protection and block-origin integrations on the NeoForge game bus. */
public final class ExpeditionPermissionEvent extends Event implements ICancellableEvent {
    private final ServerPlayer owner;
    private final Companion companion;
    private final BlockPos position;
    private final BlockState state;
    private final ExpeditionProtection.Operation operation;
    private boolean claimAccess;
    private boolean naturalOrigin;

    ExpeditionPermissionEvent(ServerPlayer owner, Companion companion, BlockPos position, BlockState state,
                              ExpeditionProtection.Operation operation) {
        this.owner = owner;
        this.companion = companion;
        this.position = position.immutable();
        this.state = state;
        this.operation = operation;
    }

    public ServerPlayer owner() { return owner; }
    public Companion companion() { return companion; }
    public ServerLevel level() { return owner.serverLevel(); }
    public BlockPos position() { return position; }
    public BlockState state() { return state; }
    public ExpeditionProtection.Operation operation() { return operation; }

    /** Confirm only after evaluating all claim rules that apply to this owner and position. */
    public void confirmClaimAccess() { claimAccess = true; }

    /** Confirm only with evidence that the block is natural and outside a player-built structure. */
    public void confirmNaturalOrigin() { naturalOrigin = true; }

    boolean isVerified() { return claimAccess && naturalOrigin; }
}
