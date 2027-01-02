package com.thirteenalter.eternalfriends;
import java.util.function.Consumer;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

public record Resonance(int kind,float intensity) implements CustomPacketPayload {
    public static final Type<Resonance> TYPE=new Type<>(EternalFriends.id("resonance"));
    public static final StreamCodec<RegistryFriendlyByteBuf,Resonance> CODEC=new StreamCodec<>(){
        public Resonance decode(RegistryFriendlyByteBuf b){return new Resonance(b.readVarInt(),b.readFloat());}
        public void encode(RegistryFriendlyByteBuf b,Resonance p){b.writeVarInt(p.kind);b.writeFloat(p.intensity);}
    };
    // No reference to client classes on a dedicated server.
    private static volatile Consumer<Resonance> receiver=p->{};
    public static void clientReceiver(Consumer<Resonance> listener){receiver=listener;}
    @Override public Type<Resonance> type(){return TYPE;}
    public static void register(RegisterPayloadHandlersEvent event){event.registrar("1").playToClient(TYPE,CODEC,(p,ctx)->ctx.enqueueWork(()->receiver.accept(p)));}
    public static void send(ServerPlayer owner, int kind, float intensity) {
        if (Settings.PULSE.get() && owner.connection != null && owner.connection.hasChannel(TYPE)) {
            PacketDistributor.sendToPlayer(owner, new Resonance(kind, intensity));
        }
    }
}
