package com.thirteenalter.eternalfriends.core;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

/** Single-thread-owned ledger. Only the current credential authorizes item use. */
public final class BondLedger {
    private final Map<UUID, UUID> credentials = new HashMap<>();
    private final Map<UUID, UUID> bonds = new HashMap<>();
    private final Set<UUID> companions = new HashSet<>();

    public UUID credential(UUID owner) {
        return credentials.get(owner);
    }

    public boolean authorized(UUID owner, UUID token) {
        return owner != null && token != null && token.equals(credentials.get(owner));
    }

    public void issue(UUID owner, UUID token) {
        credentials.put(Objects.requireNonNull(owner), Objects.requireNonNull(token));
    }

    public UUID companion(UUID owner) {
        return bonds.get(owner);
    }

    public boolean bind(UUID owner, UUID companion) {
        if (owner == null || companion == null || !credentials.containsKey(owner)
                || bonds.containsKey(owner) || !companions.add(companion)) {
            return false;
        }
        bonds.put(owner, companion);
        return true;
    }

    public boolean release(UUID owner, UUID companion) {
        if (companion == null || !bonds.remove(owner, companion)) {
            return false;
        }
        companions.remove(companion);
        return true;
    }

    public BondLedger copy() {
        var copy = new BondLedger();
        copy.credentials.putAll(credentials);
        copy.bonds.putAll(bonds);
        copy.companions.addAll(companions);
        return copy;
    }

    public Map<UUID, UUID> credentials() {
        return Map.copyOf(credentials);
    }

    public Map<UUID, UUID> bonds() {
        return Map.copyOf(bonds);
    }
}
