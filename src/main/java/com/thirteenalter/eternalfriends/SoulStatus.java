package com.thirteenalter.eternalfriends;

import java.util.UUID;
import java.util.function.BiConsumer;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import org.jetbrains.annotations.Nullable;

/** A snapshot of recovery progress. Receiving status never plays a one-shot effect. */
record SoulStatus(UUID owner, @Nullable UUID companion, int remainingTicks, boolean paused, int distress) implements CustomPacketPayload {
    static final int UNAVAILABLE = -1;
    static final Type<SoulStatus> TYPE = new Type<>(EternalFriends.id("soul_status"));
    private static final StreamCodec<RegistryFriendlyByteBuf, SoulStatus> CODEC = new StreamCodec<>() {
        @Override
        public SoulStatus decode(RegistryFriendlyByteBuf buffer) {
            UUID owner = buffer.readUUID();
            UUID companion = buffer.readBoolean() ? buffer.readUUID() : null;
            return new SoulStatus(owner, companion, buffer.readVarInt(), buffer.readBoolean(), buffer.readUnsignedByte());
        }

        @Override
        public void encode(RegistryFriendlyByteBuf buffer, SoulStatus status) {
            buffer.writeUUID(status.owner());
            UUID companion = status.companion();
            buffer.writeBoolean(companion != null);
            if (companion != null) {
                buffer.writeUUID(companion);
            }
            buffer.writeVarInt(status.remainingTicks());
            buffer.writeBoolean(status.paused());
            buffer.writeByte(status.distress());
        }
    };
    private static volatile BiConsumer<SoulStatus, Player> receiver = (status, player) -> {};

    static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("2").optional().playToClient(TYPE, CODEC, (status, context) -> receiver.accept(status, context.player()));
    }

    static void clientReceiver(BiConsumer<SoulStatus, Player> listener) { receiver = listener; }

    static SoulStatus capture(ServerPlayer owner) {
        CovenantData ledger = CovenantData.get(owner.server);
        UUID ownerId = owner.getUUID();
        UUID companionId = ledger.companion(ownerId);
        if (companionId == null) {
            return new SoulStatus(ownerId, null, 0, false, 0);
        }
        Companion companion = ledger.loaded(owner.server, ownerId);
        if (companion == null) {
            return new SoulStatus(ownerId, companionId, UNAVAILABLE, true, 0);
        }
        return new SoulStatus(ownerId, companionId, companion.recoveryTicks(), companion.isRecoveryPaused(owner), companion.soulDistress());
    }

    @Override
    public Type<SoulStatus> type() { return TYPE; }
}
