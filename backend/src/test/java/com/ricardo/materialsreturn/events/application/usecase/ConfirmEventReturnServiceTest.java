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

class ConfirmEventReturnServiceTest {

    private final EventRepository repository = mock(EventRepository.class);
    private final ConfirmEventReturnService service =
            new ConfirmEventReturnService(repository);

    private CourseEvent pendingEvent() {
        return new CourseEvent(
                "267776", UUID.randomUUID(),
                List.of(new EventItem("PR.0354", 20, 11))
        );
    }

    @Test
    void shouldConfirmReturnAndPreserveQuantities() {
        when(repository.findByNumber("267776"))
                .thenReturn(Optional.of(pendingEvent()));
        when(repository.confirmReturnIfPending("267776")).thenReturn(true);

        CourseEvent result = service.confirm(" 267776 ");

        assertEquals(ReturnStatus.ENTREGUE, result.getReturnStatus());
        assertEquals(9, result.getItems().getFirst().getReturnQuantity());
        verify(repository).confirmReturnIfPending("267776");
    }

    @Test
    void shouldRejectMissingEvent() {
        when(repository.findByNumber("267776")).thenReturn(Optional.empty());

        assertThrows(EventNotFoundException.class, () ->
                service.confirm("267776")
        );

        verify(repository, never()).confirmReturnIfPending(anyString());
    }

    @Test
    void shouldRejectAlreadyDeliveredEvent() {
        CourseEvent event = pendingEvent();
        event.confirmReturn();
        when(repository.findByNumber("267776")).thenReturn(Optional.of(event));

        assertThrows(IllegalStateException.class, () ->
                service.confirm("267776")
        );

        verify(repository, never()).confirmReturnIfPending(anyString());
    }

    @Test
    void shouldRejectConcurrentStatusChange() {
        when(repository.findByNumber("267776"))
                .thenReturn(Optional.of(pendingEvent()));
        when(repository.confirmReturnIfPending("267776")).thenReturn(false);

        assertThrows(IllegalStateException.class, () ->
                service.confirm("267776")
        );
    }

    @Test
    void shouldRejectEventWithoutLeftovers() {
        CourseEvent event = new CourseEvent(
                "267776", UUID.randomUUID(),
                List.of(new EventItem("PR.0354", 20, 20))
        );
        when(repository.findByNumber("267776")).thenReturn(Optional.of(event));

        assertThrows(IllegalStateException.class, () ->
                service.confirm("267776")
        );

        verify(repository, never()).confirmReturnIfPending(anyString());
    }
}
