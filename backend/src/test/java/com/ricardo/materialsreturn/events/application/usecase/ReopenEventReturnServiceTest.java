package com.ricardo.materialsreturn.events.application.usecase;

import com.ricardo.materialsreturn.events.application.exception.EventNotFoundException;
import com.ricardo.materialsreturn.events.application.port.out.EventRepository;
import com.ricardo.materialsreturn.events.domain.*;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ReopenEventReturnServiceTest {

    private final EventRepository repository = mock(EventRepository.class);
    private final ReopenEventReturnService service =
            new ReopenEventReturnService(repository);

    private CourseEvent deliveredEvent() {
        CourseEvent event = new CourseEvent(
                "267776", UUID.randomUUID(),
                List.of(new EventItem("PR.0354", 20, 11))
        );
        event.confirmReturn();
        return event;
    }

    @Test
    void shouldReopenAndPreserveQuantities() {
        when(repository.findByNumber("267776"))
                .thenReturn(Optional.of(deliveredEvent()));
        when(repository.reopenReturnIfDelivered("267776")).thenReturn(true);

        CourseEvent result = service.reopen(" 267776 ");

        assertEquals(ReturnStatus.NAO_ENTREGUE, result.getReturnStatus());
        assertEquals(9, result.getItems().getFirst().getReturnQuantity());
        verify(repository).reopenReturnIfDelivered("267776");
    }

    @Test
    void shouldRejectMissingEvent() {
        when(repository.findByNumber("267776")).thenReturn(Optional.empty());

        assertThrows(EventNotFoundException.class, () ->
                service.reopen("267776")
        );

        verify(repository, never()).reopenReturnIfDelivered(anyString());
    }

    @Test
    void shouldRejectPendingEvent() {
        CourseEvent event = new CourseEvent(
                "267776", UUID.randomUUID(),
                List.of(new EventItem("PR.0354", 20, 11))
        );
        when(repository.findByNumber("267776")).thenReturn(Optional.of(event));

        assertThrows(IllegalStateException.class, () ->
                service.reopen("267776")
        );

        verify(repository, never()).reopenReturnIfDelivered(anyString());
    }

    @Test
    void shouldRejectConcurrentStatusChange() {
        when(repository.findByNumber("267776"))
                .thenReturn(Optional.of(deliveredEvent()));
        when(repository.reopenReturnIfDelivered("267776")).thenReturn(false);

        assertThrows(IllegalStateException.class, () ->
                service.reopen("267776")
        );
    }
}
