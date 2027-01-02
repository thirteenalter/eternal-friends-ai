package com.thirteenalter.eternalfriends;
import java.util.UUID;
import java.util.function.BiConsumer;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

public record Resonance(UUID owner, UUID companion, long cycle, long tick, int kind, float intensity,
                        boolean showPulse, boolean playSound) implements CustomPacketPayload {
    static final int DAMAGE = 0;
    static final int COLLAPSE = 1;
    static final int RECOVERED = 2;
    public static final Type<Resonance> TYPE=new Type<>(EternalFriends.id("resonance"));
    public static final StreamCodec<RegistryFriendlyByteBuf,Resonance> CODEC=new StreamCodec<>(){
        @Override
        public Resonance decode(RegistryFriendlyByteBuf buffer) {
            return new Resonance(buffer.readUUID(), buffer.readUUID(), buffer.readVarLong(), buffer.readVarLong(),
                    buffer.readVarInt(), buffer.readFloat(), buffer.readBoolean(), buffer.readBoolean());
        }

        @Override
        public void encode(RegistryFriendlyByteBuf buffer, Resonance pulse) {
            buffer.writeUUID(pulse.owner());
            buffer.writeUUID(pulse.companion());
            buffer.writeVarLong(pulse.cycle());
            buffer.writeVarLong(pulse.tick());
            buffer.writeVarInt(pulse.kind());
            buffer.writeFloat(pulse.intensity());
            buffer.writeBoolean(pulse.showPulse());
            buffer.writeBoolean(pulse.playSound());
        }
    };
    // No reference to client classes on a dedicated server.
    private static volatile BiConsumer<Resonance, Player> receiver = (pulse, player) -> {};
    public static void clientReceiver(BiConsumer<Resonance, Player> listener) { receiver = listener; }
    @Override public Type<Resonance> type(){return TYPE;}
    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("2").playToClient(TYPE, CODEC, (pulse, context) -> receiver.accept(pulse, context.player()));
    }
    static boolean send(Companion companion, ServerPlayer owner, int kind, float intensity) {
        boolean visual = Settings.PULSE.get();
        boolean audio = Settings.SOUL_AUDIO.get();
        if ((kind == DAMAGE && !visual && !audio) || owner.connection == null || !owner.connection.hasChannel(TYPE)
                || CovenantData.get(owner.server).loaded(owner.server, owner.getUUID()) != companion) {
            return false;
        }
        PacketDistributor.sendToPlayer(owner, new Resonance(owner.getUUID(), companion.getUUID(), companion.recoveryCycle(),
                companion.level().getGameTime(), kind, intensity, visual, audio));
        return true;
    }
}
