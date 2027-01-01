package com.thirteenalter.eternalfriends.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.UUID;
import org.junit.jupiter.api.Test;

class BondLedgerTest {
    @Test
    void stagingAndReleasingAReservationPreservesOtherBonds() {
        UUID owner = UUID.randomUUID();
        UUID otherOwner = UUID.randomUUID();
        UUID companion = UUID.randomUUID();
        UUID otherCompanion = UUID.randomUUID();
        var original = new BondLedger();
        original.issue(owner, UUID.randomUUID());
        original.issue(otherOwner, UUID.randomUUID());
        assertTrue(original.bind(otherOwner, otherCompanion));

        BondLedger staged = original.copy();
        assertTrue(staged.bind(owner, companion));
        assertNull(original.companion(owner));
        assertFalse(staged.bind(owner, UUID.randomUUID()));
        assertFalse(staged.release(owner, otherCompanion));
        assertFalse(staged.release(otherOwner, companion));
        assertTrue(staged.release(owner, companion));
        assertNull(staged.companion(owner));
        assertEquals(otherCompanion, staged.companion(otherOwner));
        assertTrue(staged.bind(owner, companion));
    }

    @Test
    void aStagedTokenRotationKeepsTheSameCompanionAndRevokesOnlyTheOldToken() {
        UUID owner = UUID.randomUUID();
        UUID otherOwner = UUID.randomUUID();
        UUID oldToken = UUID.randomUUID();
        UUID newToken = UUID.randomUUID();
        UUID otherToken = UUID.randomUUID();
        UUID companion = UUID.randomUUID();
        var original = new BondLedger();
        original.issue(owner, oldToken);
        original.issue(otherOwner, otherToken);
        assertTrue(original.bind(owner, companion));

        BondLedger staged = original.copy();
        staged.issue(owner, newToken);
        assertTrue(original.authorized(owner, oldToken));
        assertFalse(original.authorized(owner, newToken));
        assertFalse(staged.authorized(owner, oldToken));
        assertTrue(staged.authorized(owner, newToken));
        assertFalse(staged.authorized(otherOwner, newToken));
        assertTrue(staged.authorized(otherOwner, otherToken));
        assertEquals(companion, staged.companion(owner));
        assertFalse(staged.bind(otherOwner, companion));
    }
}
