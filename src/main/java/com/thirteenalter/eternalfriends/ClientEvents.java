package com.thirteenalter.eternalfriends;
import com.thirteenalter.eternalfriends.core.Recovery;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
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
    private static final long PULSE_DURATION = 600_000_000L;
    private static long until;
    private static float strength;
    private static int pulseColor;
    private static SoulStatus soulStatus;
    private static SoundInstance currentSound;
    private static UUID eventCompanion;
    private static long lastDamageTick = -1;
    private static long lastCollapseCycle;
    private static long lastRecoveryCycle;
    private static long importantUntil;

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
                && status.remainingTicks() >= SoulStatus.UNAVAILABLE && status.remainingTicks() <= Recovery.MAX_DURATION_TICKS
                && status.distress() >= 0 && status.distress() <= 3) {
            soulStatus = status;
        }
    }

    private static void receivePulse(Resonance pulse, Player recipient) {
        Minecraft client = Minecraft.getInstance();
        if (recipient == null || recipient != client.player || recipient.level() != client.level
                || !pulse.owner().equals(recipient.getUUID()) || pulse.cycle() < 0 || pulse.tick() < 0
                || pulse.kind() < Resonance.DAMAGE || pulse.kind() > Resonance.RECOVERED || !Float.isFinite(pulse.intensity())
                || (soulStatus != null && soulStatus.companion() != null && !pulse.companion().equals(soulStatus.companion()))) {
            return;
        }
        if (!pulse.companion().equals(eventCompanion)) {
            resetEventHistory();
            eventCompanion = pulse.companion();
        }
        long now = System.nanoTime();
        if (!acceptEvent(pulse) || (pulse.kind() == Resonance.DAMAGE && importantUntil != 0 && now - importantUntil < 0)) {
            return;
        }
        if (pulse.kind() != Resonance.DAMAGE) {
            importantUntil = now + PULSE_DURATION;
            if (ClientSettings.RECOVERY_NOTIFICATIONS.get()) {
                recipient.displayClientMessage(Component.translatable(pulse.kind() == Resonance.COLLAPSE
                        ? "message.eternalfriends.collapse" : "message.eternalfriends.recovered"), false);
            }
        }
        if (pulse.showPulse()) {
            strength = Math.clamp(pulse.intensity(), 0, 1);
            pulseColor = pulse.kind() == Resonance.RECOVERED ? 0x78C5CF : 0x268CFF;
            until = now + PULSE_DURATION;
        }
        if (pulse.playSound() && ClientSettings.HEARTBEAT_VOLUME.get() > 0) {
            stopSoulSound();
            SoundEvent sound = switch (pulse.kind()) {
                case Resonance.COLLAPSE -> EternalFriends.COLLAPSE.get();
                case Resonance.RECOVERED -> EternalFriends.RECOVER.get();
                default -> EternalFriends.PULSE.get();
            };
            float volume = ClientSettings.HEARTBEAT_VOLUME.get().floatValue() * (pulse.kind() == Resonance.DAMAGE ? .4f : .65f);
            currentSound = SimpleSoundInstance.forUI(sound, 1, volume);
            client.getSoundManager().play(currentSound);
        }
    }

    private static boolean acceptEvent(Resonance pulse) {
        if (pulse.kind() == Resonance.DAMAGE) {
            if (pulse.cycle() < lastCollapseCycle || (lastDamageTick >= 0 && pulse.tick() - lastDamageTick < 8)) {
                return false;
            }
            lastDamageTick = pulse.tick();
        } else if (pulse.kind() == Resonance.COLLAPSE) {
            if (pulse.cycle() <= Math.max(lastCollapseCycle, lastRecoveryCycle)) {
                return false;
            }
            lastCollapseCycle = pulse.cycle();
        } else {
            if (pulse.cycle() <= lastRecoveryCycle || pulse.cycle() < lastCollapseCycle) {
                return false;
            }
            lastRecoveryCycle = pulse.cycle();
        }
        return true;
    }

    @SubscribeEvent
    public static void onLogin(ClientPlayerNetworkEvent.LoggingIn event) {
        clearPulse();
        soulStatus = null;
        resetEventHistory();
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        clearPulse();
        soulStatus = null;
        resetEventHistory();
    }

    @SubscribeEvent
    public static void onRespawn(ClientPlayerNetworkEvent.Clone event) { clearPulse(); }

    private static void clearPulse() {
        until = 0;
        strength = 0;
        importantUntil = 0;
        stopSoulSound();
    }

    private static void stopSoulSound() {
        if (currentSound != null) {
            Minecraft.getInstance().getSoundManager().stop(currentSound);
            currentSound = null;
        }
    }

    private static void resetEventHistory() {
        eventCompanion = null;
        lastDamageTick = -1;
        lastCollapseCycle = 0;
        lastRecoveryCycle = 0;
    }
    @SubscribeEvent public static void renderer(EntityRenderersEvent.RegisterRenderers e){e.registerEntityRenderer(EternalFriends.COMPANION.get(),Renderer::new);}
    @SubscribeEvent
    public static void hud(RegisterGuiLayersEvent event) {
        event.registerAboveAll(EternalFriends.id("soul_pulse"), (graphics, delta) -> drawPulse(graphics));
        event.registerAboveAll(EternalFriends.id("soul_status"), (graphics, delta) -> drawSoulStatus(graphics));
    }

    private static void drawPulse(GuiGraphics graphics) {
        Minecraft client = Minecraft.getInstance();
        if (client.player == null || client.options.hideGui) {
            return;
        }
        float time = Math.clamp((until - System.nanoTime()) / (float) PULSE_DURATION, 0, 1);
        int alpha = (int) (100 * time * strength * ClientSettings.SOUL_PULSE_INTENSITY.get());
        int width = graphics.guiWidth();
        int height = graphics.guiHeight();
        int band = ClientSettings.REDUCED_MOTION.get() ? 3 : 4 + (int) (8 * (1 - time));
        if (alpha <= 0 || width <= band * 2 || height <= band * 2) {
            return;
        }
        for (int pixel = 0; pixel < band; pixel++) {
            int color = ((alpha * (band - pixel) / band) << 24) | pulseColor;
            graphics.fill(pixel, pixel, width - pixel, pixel + 1, color);
            graphics.fill(pixel, height - pixel - 1, width - pixel, height - pixel, color);
            graphics.fill(pixel, pixel + 1, pixel + 1, height - pixel - 1, color);
            graphics.fill(width - pixel - 1, pixel + 1, width - pixel, height - pixel - 1, color);
        }
    }

    private static void drawSoulStatus(GuiGraphics graphics) {
        Minecraft client = Minecraft.getInstance();
        SoulStatus status = soulStatus;
        if (client.player == null || client.options.hideGui || status == null || status.companion() == null
                || !status.owner().equals(client.player.getUUID())) {
            return;
        }
        Component text;
        if (status.remainingTicks() != 0) {
            if (!ClientSettings.RECOVERY_HUD.get()) {
                return;
            }
            text = status.remainingTicks() == SoulStatus.UNAVAILABLE
                    ? Component.translatable("hud.eternalfriends.soul_unavailable")
                    : Component.translatable(status.paused() ? "hud.eternalfriends.recovery_paused" : "hud.eternalfriends.recovery",
                            (status.remainingTicks() + 19) / 20);
        } else {
            if (status.distress() == 0 || (status.distress() == 3 && !ClientSettings.CRITICAL_HEALTH_WARNING.get())) {
                return;
            }
            text = Component.translatable("message.eternalfriends.distress." + status.distress());
        }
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
