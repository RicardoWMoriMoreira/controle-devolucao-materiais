package com.ricardo.materialsreturn.events.domain;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class EventItemTest {

    @Test
    void shouldCalculateNineUnitsToReturn() {
        EventItem item = new EventItem("PR.0354", 20, 11);

        assertEquals(20, item.getReceivedQuantity());
        assertEquals(11, item.getDistributedQuantity());
        assertEquals(9, item.getReturnQuantity());
    }

    @Test
    void shouldAcceptZeroQuantities() {
        EventItem item = new EventItem("SN.0201", 0, 0);

        assertEquals(0, item.getReturnQuantity());
    }

    @Test
    void shouldReturnZeroWhenEverythingWasDistributed() {
        EventItem item = new EventItem("MA.0037", 20, 20);

        assertEquals(0, item.getReturnQuantity());
    }

    @Test
    void shouldRejectNegativeQuantities() {
        assertThrows(IllegalArgumentException.class, () ->
                new EventItem("PR.0354", -1, 0)
        );

        assertThrows(IllegalArgumentException.class, () ->
                new EventItem("PR.0354", 20, -1)
        );
    }

    @Test
    void shouldRejectDistributionAboveReceivedQuantity() {
        assertThrows(IllegalArgumentException.class, () ->
                new EventItem("PR.0354", 20, 21)
        );
    }

    @Test
    void shouldRejectMissingMaterialCode() {
        for (String code : new String[]{null, "", "   "}) {
            assertThrows(IllegalArgumentException.class, () ->
                    new EventItem(code, 20, 11)
            );
        }
    }
}
