package com.thirteenalter.eternalfriends;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.component.CustomData;
import java.util.UUID;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.sounds.SoundSource;

public final class CovenantItem extends Item {
    private final boolean seal;
    public CovenantItem(boolean seal,Properties p){super(p);this.seal=seal;}
    static ItemStack bound(Item item,UUID owner,UUID token){
        ItemStack stack=new ItemStack(item); CompoundTag tag=new CompoundTag();tag.putUUID("Owner",owner);tag.putUUID("Credential",token);
        stack.set(DataComponents.CUSTOM_DATA,CustomData.of(tag));return stack;
    }
    static boolean belongs(ItemStack stack,UUID owner,CovenantData ledger){
        var data=stack.get(DataComponents.CUSTOM_DATA);if(data==null)return false;
        var tag=data.copyTag();return tag.hasUUID("Owner")&&owner.equals(tag.getUUID("Owner"))&&tag.hasUUID("Credential")&&ledger.authorized(owner,tag.getUUID("Credential"));
    }
    @Override public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand){
        ItemStack held=player.getItemInHand(hand);
        if(!(player instanceof ServerPlayer p)||!(level instanceof ServerLevel sl))return InteractionResultHolder.sidedSuccess(held,level.isClientSide);
        var ledger=CovenantData.get(p.server);
        if(!belongs(held,p.getUUID(),ledger)){p.sendSystemMessage(Component.translatable("message.eternalfriends.not_owner"));return InteractionResultHolder.fail(held);}
        var existing=ledger.companion(p.getUUID());
        if(existing!=null){
            Companion c=ledger.loaded(p.server,p.getUUID());
            if(c==null){p.sendSystemMessage(Component.translatable("message.eternalfriends.unloaded"));return InteractionResultHolder.fail(held);}
            if(p.isShiftKeyDown() && c.level()==sl && !c.downed()){
                BlockPos pos=safeNear(sl,p);if(pos!=null){c.getNavigation().stop();c.setTarget(null);c.moveTo(pos.getX()+.5,pos.getY(),pos.getZ()+.5,p.getYRot(),0);c.setStay(false);}
                else p.sendSystemMessage(Component.translatable("message.eternalfriends.no_space"));
            }
            c.status(p);
            if(!seal){p.setItemInHand(hand,bound(EternalFriends.SEAL.get(),p.getUUID(),ledger.credential(p.getUUID())));return InteractionResultHolder.success(p.getItemInHand(hand));}
            return InteractionResultHolder.success(held);
        }
        if(seal)return InteractionResultHolder.fail(held);
        BlockPos pos=safeNear(sl,p);if(pos==null){p.sendSystemMessage(Component.translatable("message.eternalfriends.no_space"));return InteractionResultHolder.fail(held);}
        Companion c=EternalFriends.COMPANION.get().create(sl);if(c==null)return InteractionResultHolder.fail(held);
        c.initialize(p,p.isShiftKeyDown());c.moveTo(pos.getX()+.5,pos.getY(),pos.getZ()+.5,p.getYRot(),0);
        if(!sl.addFreshEntity(c))return InteractionResultHolder.fail(held);
        if(!ledger.bind(p.getUUID(),c.getUUID())){c.discard();return InteractionResultHolder.fail(held);}
        p.setItemInHand(hand,bound(EternalFriends.SEAL.get(),p.getUUID(),ledger.credential(p.getUUID())));
        p.playNotifySound(EternalFriends.SUMMON.get(),SoundSource.PLAYERS,.8f,1f);
        p.sendSystemMessage(Component.translatable("message.eternalfriends.summoned",c.getName()));
        return InteractionResultHolder.success(p.getItemInHand(hand));
    }
    static BlockPos safeNear(ServerLevel l,ServerPlayer p){
        BlockPos base=p.blockPosition();
        for(int dy=-1;dy<=1;dy++)for(int dx=-2;dx<=2;dx++)for(int dz=-2;dz<=2;dz++){
            if(Math.abs(dx)+Math.abs(dz)<2)continue;BlockPos q=base.offset(dx,dy,dz);
            if(!l.hasChunkAt(q)||!l.getWorldBorder().isWithinBounds(q)||!l.getBlockState(q).isAir()||!l.getBlockState(q.above()).isAir()||!l.getBlockState(q.below()).isSolidRender(l,q.below())||!l.getFluidState(q).isEmpty())continue;
            if(!l.getFluidState(q.below()).isEmpty()||!l.getFluidState(q.above()).isEmpty()||l.getBlockState(q.below()).is(net.minecraft.world.level.block.Blocks.MAGMA_BLOCK))continue;
            if(l.noCollision(new AABB(q.getX()+.2,q.getY(),q.getZ()+.2,q.getX()+.8,q.getY()+1.8,q.getZ()+.8)))return q;
        }return null;
    }
}
