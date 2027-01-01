package com.thirteenalter.eternalfriends;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.*;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;

@EventBusSubscriber(modid=EternalFriends.ID,value=Dist.CLIENT)
public final class ClientEvents {
    private static long until;
    private static float strength;
    @SubscribeEvent public static void setup(FMLClientSetupEvent e){e.enqueueWork(()->Resonance.clientReceiver(p->{if(p.kind()<0||p.kind()>2||!Float.isFinite(p.intensity()))return;strength=Math.clamp(p.intensity(),0,1);until=System.nanoTime()+600_000_000L;}));}
    @SubscribeEvent public static void renderer(EntityRenderersEvent.RegisterRenderers e){e.registerEntityRenderer(EternalFriends.COMPANION.get(),Renderer::new);}
    @SubscribeEvent public static void hud(RegisterGuiLayersEvent e){e.registerAboveAll(EternalFriends.id("soul_pulse"),(g,dt)->{
        if(Minecraft.getInstance().player==null){until=0;return;}
        float t=Math.clamp((until-System.nanoTime())/600_000_000f,0,1);if(t<=0)return;
        int w=g.guiWidth(),h=g.guiHeight(),a=(int)(100*t*strength);if(w<24||h<24)return;
        for(int i=0;i<12;i++){int c=((int)(a*(12-i)/12f)<<24)|0x268cff;g.fill(i,i,w-i,i+1,c);g.fill(i,h-i-1,w-i,h-i,c);g.fill(i,i+1,i+1,h-i-1,c);g.fill(w-i-1,i+1,w-i,h-i-1,c);}
    });}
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
