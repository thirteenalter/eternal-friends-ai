package com.thirteenalter.eternalfriends;
import com.thirteenalter.eternalfriends.core.Recovery;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;

@EventBusSubscriber(modid=EternalFriends.ID,value=Dist.CLIENT)
public final class ClientEvents {
    private static long until;
    private static float strength;
    private static SoulStatus soulStatus;

    @SubscribeEvent
    public static void registerScreens(RegisterMenuScreensEvent event) {
        event.register(EternalFriends.SMALL_PACK.get(), ContainerScreen::new);
        event.register(EternalFriends.LARGE_PACK.get(), ContainerScreen::new);
    }
    @SubscribeEvent
    public static void setup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            Resonance.clientReceiver(ClientEvents::receivePulse);
            SoulStatus.clientReceiver(ClientEvents::receiveSoulStatus);
        });
    }

    private static void receiveSoulStatus(SoulStatus status, Player recipient) {
        if (recipient != null && recipient == Minecraft.getInstance().player && status.owner().equals(recipient.getUUID())
                && status.remainingTicks() >= SoulStatus.UNAVAILABLE && status.remainingTicks() <= Recovery.MAX_DURATION_TICKS) {
            soulStatus = status;
        }
    }

    private static void receivePulse(Resonance pulse, Player recipient) {
        Minecraft client = Minecraft.getInstance();
        if (recipient == null || recipient != client.player || recipient.level() != client.level
                || pulse.kind() < 0 || pulse.kind() > 2 || !Float.isFinite(pulse.intensity())) {
            return;
        }
        strength = Math.clamp(pulse.intensity(), 0, 1);
        until = System.nanoTime() + 600_000_000L;
    }

    @SubscribeEvent
    public static void onLogin(ClientPlayerNetworkEvent.LoggingIn event) {
        clearPulse();
        soulStatus = null;
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        clearPulse();
        soulStatus = null;
    }

    @SubscribeEvent
    public static void onRespawn(ClientPlayerNetworkEvent.Clone event) { clearPulse(); }

    private static void clearPulse() {
        until = 0;
        strength = 0;
    }
    @SubscribeEvent public static void renderer(EntityRenderersEvent.RegisterRenderers e){e.registerEntityRenderer(EternalFriends.COMPANION.get(),Renderer::new);}
    @SubscribeEvent public static void hud(RegisterGuiLayersEvent e){e.registerAboveAll(EternalFriends.id("soul_pulse"),(g,dt)->{
        if(Minecraft.getInstance().player==null){clearPulse();return;}
        float t=Math.clamp((until-System.nanoTime())/600_000_000f,0,1);if(t<=0)return;
        int w=g.guiWidth(),h=g.guiHeight(),a=(int)(100*t*strength);if(w<24||h<24)return;
        for(int i=0;i<12;i++){int c=((int)(a*(12-i)/12f)<<24)|0x268cff;g.fill(i,i,w-i,i+1,c);g.fill(i,h-i-1,w-i,h-i,c);g.fill(i,i+1,i+1,h-i-1,c);g.fill(w-i-1,i+1,w-i,h-i-1,c);}
    });e.registerAboveAll(EternalFriends.id("soul_status"),(graphics, delta)->drawSoulStatus(graphics));}

    private static void drawSoulStatus(GuiGraphics graphics) {
        Minecraft client = Minecraft.getInstance();
        SoulStatus status = soulStatus;
        if (client.player == null || client.options.hideGui || status == null || status.companion() == null
                || status.remainingTicks() == 0 || !status.owner().equals(client.player.getUUID())) {
            return;
        }
        Component text = status.remainingTicks() == SoulStatus.UNAVAILABLE
                ? Component.translatable("hud.eternalfriends.soul_unavailable")
                : Component.translatable(status.paused() ? "hud.eternalfriends.recovery_paused" : "hud.eternalfriends.recovery",
                        (status.remainingTicks() + 19) / 20);
        int x = Math.max(4, graphics.guiWidth() - client.font.width(text) - 8);
        graphics.drawString(client.font, text, x, 8, 0xFF9CC3FF, true);
    }
    static final class Renderer extends software.bernie.geckolib.renderer.GeoEntityRenderer<Companion> {
        Renderer(EntityRendererProvider.Context ctx){super(ctx,new RoyalModel());this.shadowRadius=.4f;}
    }
    static final class RoyalModel extends software.bernie.geckolib.model.GeoModel<Companion> {
        private int variant(Companion c){return Math.clamp(c.skin(),0,11);}
        @Override public ResourceLocation getModelResource(Companion c){return EternalFriends.id("geo/royal_"+variant(c)+".geo.json");}
        @Override public ResourceLocation getTextureResource(Companion c){return EternalFriends.id("textures/geo/royal_"+variant(c)+".png");}
        @Override public ResourceLocation getAnimationResource(Companion c){return EternalFriends.id("animations/royal.animation.json");}
    }
}
