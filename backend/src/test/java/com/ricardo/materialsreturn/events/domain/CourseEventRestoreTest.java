package com.ricardo.materialsreturn.events.domain;

import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class CourseEventRestoreTest {

    @Test
    void shouldRestoreDeliveredEventWithoutChangingQuantities() {
        CourseEvent event = CourseEvent.restore(
                "267776", UUID.randomUUID(),
                List.of(new EventItem("PR.0354", 20, 11)),
                ReturnStatus.ENTREGUE
        );

        assertEquals(ReturnStatus.ENTREGUE, event.getReturnStatus());
        assertEquals(9, event.getItems().getFirst().getReturnQuantity());
    }

    @Test
    void shouldRestoreEventWithoutLeftovers() {
        CourseEvent event = CourseEvent.restore(
                "267776", UUID.randomUUID(),
                List.of(new EventItem("PR.0354", 20, 20)),
                ReturnStatus.SEM_MATERIAIS_A_DEVOLVER
        );

        assertEquals(
                ReturnStatus.SEM_MATERIAIS_A_DEVOLVER,
                event.getReturnStatus()
        );
    }

    @Test
    void shouldRejectStatusIncompatibleWithLeftovers() {
        assertThrows(IllegalArgumentException.class, () ->
                CourseEvent.restore(
                        "267776", UUID.randomUUID(),
                        List.of(new EventItem("PR.0354", 20, 11)),
                        ReturnStatus.SEM_MATERIAIS_A_DEVOLVER
                )
        );
    }
}
