package io.github.heatwaveqc.tyr.utilities.compat;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class SpellbookRecoveryTest {
    @Test void preferFirstEligibleSlotEvenWhenLastIsEmptyButInactive() {
        var writes = new ArrayList<Integer>();
        assertTrue(SpellbookRecovery.place(3, i -> i != 2, i -> true, writes::add));
        assertEquals(List.of(0), writes);
        writes.clear();
        assertTrue(SpellbookRecovery.place(3, i -> i != 0, i -> true, writes::add));
        assertEquals(List.of(1), writes);
    }

    @Test void sparseInventorySkipsOccupiedAndInactiveWithoutSendingEquipEventsForThem() {
        var active = List.of(true, false, true);
        var stacks = new ArrayList<>(List.of("other", "", ""));
        var checked = new ArrayList<Integer>();
        assertTrue(SpellbookRecovery.place(stacks.size(), i -> active.get(i) && stacks.get(i).isEmpty(),
            checked::add, i -> stacks.set(i, "book")));
        assertEquals(List.of(2), checked);
        assertEquals(List.of("other", "", "book"), stacks);
        assertFalse(SpellbookRecovery.place(stacks.size(), i -> active.get(i) && stacks.get(i).isEmpty(),
            i -> fail("no candidate"), i -> fail("overwrite")));
    }

    @Test void rejectedAndMissingSlotsLeaveTheStackForTombstoneFallback() {
        assertFalse(SpellbookRecovery.place(0, i -> fail(), i -> fail(), i -> fail()));
        var events = new ArrayList<Integer>();
        assertFalse(SpellbookRecovery.place(2, i -> true, i -> { events.add(i); return false; },
            i -> fail("veto ignored")));
        assertEquals(List.of(0, 1), events);
        var writes = new ArrayList<Integer>();
        assertTrue(SpellbookRecovery.place(2, i -> true, i -> i != 0, writes::add));
        assertEquals(List.of(1), writes);
    }

    @Test void providerChangesDuringValidationCannotClobberAnotherPlayersInventory() {
        var alice = new ArrayList<>(List.of("", "", ""));
        var bob = new ArrayList<>(List.of("", "existing"));
        boolean placed = SpellbookRecovery.place(alice.size(), i -> i < alice.size() && alice.get(i).isEmpty(), i -> {
            assertTrue(SpellbookRecovery.place(bob.size(), j -> bob.get(j).isEmpty(), j -> true,
                j -> bob.set(j, "bob")));
            alice.set(i, "reserved");
            alice.subList(1, alice.size()).clear();
            return true;
        }, i -> alice.set(i, "alice"));
        assertFalse(placed);
        assertEquals(List.of("reserved"), alice);
        assertEquals(List.of("bob", "existing"), bob);
    }
}
