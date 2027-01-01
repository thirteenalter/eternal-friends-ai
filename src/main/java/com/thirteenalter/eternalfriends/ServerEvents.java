package com.thirteenalter.eternalfriends;
import com.mojang.brigadier.Command;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import java.util.UUID;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

import net.neoforged.neoforge.event.entity.player.PlayerEvent;

public final class ServerEvents {
    @SubscribeEvent public void login(PlayerEvent.PlayerLoggedInEvent e){
        if(!(e.getEntity() instanceof ServerPlayer p))return;
        var d=CovenantData.get(p.server);if(d.credential(p.getUUID())==null){
            UUID token=UUID.randomUUID();
            if(p.getInventory().add(CovenantItem.bound(EternalFriends.LETTER.get(),p.getUUID(),token))) d.issue(p.getUUID(),token);
            else p.sendSystemMessage(Component.translatable("message.eternalfriends.inventory_full"));
        }
    }

    @SubscribeEvent public void commands(RegisterCommandsEvent e){
        e.getDispatcher().register(Commands.literal("eternalfriends").then(Commands.literal("recover").executes(ctx->{
            ServerPlayer p=ctx.getSource().getPlayerOrException();var d=CovenantData.get(p.server);
            var item=d.companion(p.getUUID())==null?EternalFriends.LETTER.get():EternalFriends.SEAL.get();
            for(int i=0;i<p.getInventory().getContainerSize();i++){var stack=p.getInventory().getItem(i);if(stack.is(item)&&CovenantItem.belongs(stack,p.getUUID(),d))return 0;}
            UUID token=UUID.randomUUID();
            if(!p.getInventory().add(CovenantItem.bound(item,p.getUUID(),token))){p.sendSystemMessage(Component.translatable("message.eternalfriends.inventory_full"));return 0;}
            d.issue(p.getUUID(),token);return Command.SINGLE_SUCCESS;
        })));
    }
}
