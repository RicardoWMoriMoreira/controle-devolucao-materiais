package com.ricardo.materialsreturn.events.domain;

import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class CourseEventCorrectionTest {

    private CourseEvent pendingEvent() {
        return new CourseEvent(
                "267776", UUID.randomUUID(),
                List.of(new EventItem("PR.0354", 20, 11))
        );
    }

    @Test
    void shouldRecalculateLeftovers() {
        CourseEvent event = pendingEvent();

        event.correctQuantities("PR.0354", 20, 15);

        assertEquals(5, event.getItems().getFirst().getReturnQuantity());
        assertEquals(ReturnStatus.NAO_ENTREGUE, event.getReturnStatus());
    }

    @Test
    void shouldSetNoReturnWhenAllLeftoversBecomeZero() {
        CourseEvent event = pendingEvent();

        event.correctQuantities("PR.0354", 20, 20);

        assertEquals(
                ReturnStatus.SEM_MATERIAIS_A_DEVOLVER,
                event.getReturnStatus()
        );

        event.correctQuantities("PR.0354", 20, 19);

        assertEquals(ReturnStatus.NAO_ENTREGUE, event.getReturnStatus());
        assertEquals(1, event.getItems().getFirst().getReturnQuantity());
    }

    @Test
    void shouldRejectCorrectionUntilDeliveredEventIsReopened() {
        CourseEvent event = pendingEvent();
        event.confirmReturn();

        assertThrows(IllegalStateException.class, () ->
                event.correctQuantities("PR.0354", 20, 15)
        );
        assertEquals(9, event.getItems().getFirst().getReturnQuantity());
        assertEquals(ReturnStatus.ENTREGUE, event.getReturnStatus());

        event.reopenReturn();
        event.correctQuantities("PR.0354", 20, 15);

        assertEquals(5, event.getItems().getFirst().getReturnQuantity());
    }

    @Test
    void shouldRejectInvalidQuantitiesWithoutChangingEvent() {
        CourseEvent event = pendingEvent();

        assertThrows(IllegalArgumentException.class, () ->
                event.correctQuantities("PR.0354", 20, 21)
        );

        assertEquals(11, event.getItems().getFirst().getDistributedQuantity());
        assertEquals(9, event.getItems().getFirst().getReturnQuantity());
        assertEquals(ReturnStatus.NAO_ENTREGUE, event.getReturnStatus());
    }

    @Test
    void shouldRejectMaterialOutsideEvent() {
        CourseEvent event = pendingEvent();

        assertThrows(IllegalArgumentException.class, () ->
                event.correctQuantities("SN.0201", 20, 15)
        );

        assertEquals(1, event.getItems().size());
        assertEquals(9, event.getItems().getFirst().getReturnQuantity());
    }

    @Test
    void shouldPreserveOtherMaterialsAndTheirPendingStatus() {
        CourseEvent event = new CourseEvent(
                "267776", UUID.randomUUID(),
                List.of(
                        new EventItem("PR.0354", 20, 11),
                        new EventItem("MA.0037", 20, 11)
                )
        );

        event.correctQuantities("PR.0354", 20, 20);

        assertEquals(0, event.getItems().getFirst().getReturnQuantity());
        assertEquals(9, event.getItems().get(1).getReturnQuantity());
        assertEquals(ReturnStatus.NAO_ENTREGUE, event.getReturnStatus());
    }
}
