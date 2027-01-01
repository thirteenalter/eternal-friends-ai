package com.thirteenalter.eternalfriends;
import java.util.UUID;
import com.thirteenalter.eternalfriends.core.BondLedger;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

/** Overworld ledger. Missing/unloaded entities are never blindly respawned. */
public final class CovenantData extends SavedData {
    private final BondLedger ledger=new BondLedger();
    public static CovenantData get(MinecraftServer server){return server.overworld().getDataStorage().computeIfAbsent(new SavedData.Factory<>(CovenantData::new,CovenantData::load,null),"eternalfriends_covenants");}
    private static CovenantData load(CompoundTag t,HolderLookup.Provider lookup){
        var d=new CovenantData();var g=t.getCompound("Credentials");for(String k:g.getAllKeys())if(g.hasUUID(k))d.ledger.issue(UUID.fromString(k),g.getUUID(k));
        var b=t.getCompound("Bonds");for(String k:b.getAllKeys())if(b.hasUUID(k)&&!d.ledger.bind(UUID.fromString(k),b.getUUID(k)))throw new IllegalStateException("Invalid Eternal Friends bond ledger");
        return d;
    }
    @Override public CompoundTag save(CompoundTag t,HolderLookup.Provider lookup){
        var g=new CompoundTag();ledger.credentials().forEach((o,c)->g.putUUID(o.toString(),c));t.put("Credentials",g);
        var b=new CompoundTag();ledger.bonds().forEach((o,c)->b.putUUID(o.toString(),c));t.put("Bonds",b);return t;
    }
    public UUID credential(UUID owner){return ledger.credential(owner);}
    public boolean authorized(UUID owner,UUID token){return ledger.authorized(owner,token);}
    public void issue(UUID owner,UUID token){ledger.issue(owner,token);setDirty();}
    public UUID companion(UUID owner){return ledger.companion(owner);}
    public boolean bind(UUID owner,UUID companion){if(!ledger.bind(owner,companion))return false;setDirty();return true;}
    public Companion loaded(MinecraftServer s,UUID owner){
        UUID id=ledger.companion(owner);if(id==null)return null;
        for(var level:s.getAllLevels())if(level.getEntity(id) instanceof Companion c && owner.equals(c.ownerId()))return c;
        return null;
    }
}
