package com.thirteenalter.eternalfriends.core;
import java.util.*;
/** Single-thread-owned domain ledger. Only the current credential authorizes a command. */
public final class BondLedger {
    private final Map<UUID,UUID> credentials=new HashMap<>(), bonds=new HashMap<>();
    private final Set<UUID> companions=new HashSet<>();
    public UUID credential(UUID owner){return credentials.get(owner);}
    public boolean authorized(UUID owner,UUID token){return owner!=null&&token!=null&&token.equals(credentials.get(owner));}
    public void issue(UUID owner,UUID token){credentials.put(Objects.requireNonNull(owner),Objects.requireNonNull(token));}
    public UUID companion(UUID owner){return bonds.get(owner);}
    public boolean bind(UUID owner,UUID companion){
        if(owner==null||companion==null||!credentials.containsKey(owner)||bonds.containsKey(owner)||companions.contains(companion))return false;
        bonds.put(owner,companion);companions.add(companion);return true;
    }
    public Map<UUID,UUID> credentials(){return Map.copyOf(credentials);}
    public Map<UUID,UUID> bonds(){return Map.copyOf(bonds);}
}
