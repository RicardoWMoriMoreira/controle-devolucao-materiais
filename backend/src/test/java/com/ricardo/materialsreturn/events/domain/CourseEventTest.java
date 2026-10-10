package com.ricardo.materialsreturn.events.domain;

import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class CourseEventTest {

    @Test
    void shouldStartPendingWhenAnyMaterialHasLeftovers() {
        CourseEvent event = new CourseEvent(
                "267776", UUID.randomUUID(),
                List.of(
                        new EventItem("PR.0354", 20, 11),
                        new EventItem("SN.0201", 0, 0),
                        new EventItem("MA.0037", 20, 11)
                )
        );

        assertEquals(ReturnStatus.NAO_ENTREGUE, event.getReturnStatus());
    }

    @Test
    void shouldHaveNoReturnWhenAllLeftoversAreZero() {
        CourseEvent event = new CourseEvent(
                "267776", UUID.randomUUID(),
                List.of(
                        new EventItem("PR.0354", 20, 20),
                        new EventItem("MA.0037", 0, 0)
                )
        );

        assertEquals(
                ReturnStatus.SEM_MATERIAIS_A_DEVOLVER,
                event.getReturnStatus()
        );
        assertThrows(IllegalStateException.class, event::confirmReturn);
    }

    @Test
    void shouldConfirmReturnWithoutChangingQuantities() {
        CourseEvent event = new CourseEvent(
                "267776", UUID.randomUUID(),
                List.of(new EventItem("PR.0354", 20, 11))
        );

        event.confirmReturn();

        assertEquals(ReturnStatus.ENTREGUE, event.getReturnStatus());
        assertEquals(9, event.getItems().getFirst().getReturnQuantity());
        assertThrows(IllegalStateException.class, event::confirmReturn);
    }

    @Test
    void shouldRejectRepeatedMaterials() {
        assertThrows(IllegalArgumentException.class, () ->
                new CourseEvent(
                        "267776", UUID.randomUUID(),
                        List.of(
                                new EventItem("PR.0354", 20, 11),
                                new EventItem(" PR.0354 ", 10, 5)
                        )
                )
        );
    }

    @Test
    void shouldRejectEventWithoutItems() {
        assertThrows(IllegalArgumentException.class, () ->
                new CourseEvent("267776", UUID.randomUUID(), List.of())
        );
    }
}
