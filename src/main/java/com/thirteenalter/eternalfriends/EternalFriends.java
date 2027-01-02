package com.thirteenalter.eternalfriends;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

@Mod(EternalFriends.ID)
public final class EternalFriends {
    public static final String ID="eternalfriends";
    public static ResourceLocation id(String path){return ResourceLocation.fromNamespaceAndPath(ID,path);}
    public static final DeferredRegister<EntityType<?>> ENTITIES=DeferredRegister.create(Registries.ENTITY_TYPE,ID);
    public static final DeferredHolder<EntityType<?>,EntityType<Companion>> COMPANION=ENTITIES.register("companion",()->EntityType.Builder.<Companion>of(Companion::new,MobCategory.CREATURE).sized(.6f,1.8f).clientTrackingRange(10).noSummon().build(ID+":companion"));
    public static final DeferredRegister.Items ITEMS=DeferredRegister.createItems(ID);
    public static final DeferredHolder<Item,Item> LETTER=ITEMS.register("golden_letter",()->new CovenantItem(false,new Item.Properties().stacksTo(1).rarity(Rarity.RARE)));
    public static final DeferredHolder<Item,Item> SEAL=ITEMS.register("covenant_seal",()->new CovenantItem(true,new Item.Properties().stacksTo(1).rarity(Rarity.EPIC)));
    private static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(Registries.MENU, ID);
    static final DeferredHolder<MenuType<?>, MenuType<ChestMenu>> SMALL_PACK = MENUS.register("companion_pack",
            () -> new MenuType<>(CompanionInventoryMenu::smallClient, FeatureFlags.DEFAULT_FLAGS));
    static final DeferredHolder<MenuType<?>, MenuType<ChestMenu>> LARGE_PACK = MENUS.register("companion_pack_expanded",
            () -> new MenuType<>(CompanionInventoryMenu::largeClient, FeatureFlags.DEFAULT_FLAGS));
    private static final DeferredRegister<AttachmentType<?>> ATTACHMENTS = DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, ID);
    static final DeferredHolder<AttachmentType<?>, AttachmentType<CompanionStorage>> COMPANION_STORAGE = ATTACHMENTS.register(
            "companion_storage", () -> AttachmentType.serializable(CompanionStorage::new).copyOnDeath().build());
    public static final DeferredRegister<SoundEvent> SOUNDS=DeferredRegister.create(Registries.SOUND_EVENT,ID);
    public static final DeferredHolder<SoundEvent,SoundEvent> SUMMON=sound("covenant.summon"), PULSE=sound("soul.pulse"), COLLAPSE=sound("soul.collapse"), RECOVER=sound("soul.recover"), LEVEL=sound("progression.level");
    private static DeferredHolder<SoundEvent,SoundEvent> sound(String path){return SOUNDS.register(path,()->SoundEvent.createVariableRangeEvent(id(path)));}
    public EternalFriends(IEventBus bus, ModContainer container){
        ENTITIES.register(bus); ITEMS.register(bus); SOUNDS.register(bus);
        MENUS.register(bus); ATTACHMENTS.register(bus);
        bus.addListener(this::attributes); bus.addListener(Resonance::register); bus.addListener(SoulStatus::register);
        container.registerConfig(ModConfig.Type.SERVER, Settings.SPEC);
        container.registerConfig(ModConfig.Type.CLIENT, ClientSettings.SPEC);
        NeoForge.EVENT_BUS.register(new ServerEvents());
    }
    private void attributes(EntityAttributeCreationEvent e){e.put(COMPANION.get(),Companion.attributes().build());}
}
