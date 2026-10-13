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

class CorrectEventQuantitiesServiceTest {

    private final EventRepository repository = mock(EventRepository.class);
    private final CorrectEventQuantitiesService service =
            new CorrectEventQuantitiesService(repository);

    private CourseEvent pendingEvent() {
        return new CourseEvent(
                "267776", UUID.randomUUID(),
                List.of(new EventItem("PR.0354", 20, 11))
        );
    }

    @Test
    void shouldCorrectWithoutModifyingOriginalSnapshot() {
        CourseEvent original = pendingEvent();
        when(repository.findByNumber("267776")).thenReturn(Optional.of(original));
        when(repository.correctIfUnchanged(
                same(original), any(CourseEvent.class)
        )).thenReturn(true);

        CourseEvent corrected = service.correct(" 267776 ", "PR.0354", 20, 15, 20, 11);

        assertNotSame(original, corrected);
        assertEquals(9, original.getItems().getFirst().getReturnQuantity());
        assertEquals(5, corrected.getItems().getFirst().getReturnQuantity());
        verify(repository).correctIfUnchanged(original, corrected);
    }

    @Test
    void shouldRejectMissingEvent() {
        when(repository.findByNumber("267776")).thenReturn(Optional.empty());

        assertThrows(EventNotFoundException.class, () ->
                service.correct("267776", "PR.0354", 20, 15, 20, 11)
        );

        verify(repository, never()).correctIfUnchanged(any(), any());
    }

    @Test
    void shouldRejectDeliveredEventWithoutUpdating() {
        CourseEvent original = pendingEvent();
        original.confirmReturn();
        when(repository.findByNumber("267776")).thenReturn(Optional.of(original));

        assertThrows(IllegalStateException.class, () ->
                service.correct("267776", "PR.0354", 20, 15, 20, 11)
        );

        verify(repository, never()).correctIfUnchanged(any(), any());
    }

    @Test
    void shouldRejectInvalidQuantitiesWithoutUpdating() {
        when(repository.findByNumber("267776"))
                .thenReturn(Optional.of(pendingEvent()));

        assertThrows(IllegalArgumentException.class, () ->
                service.correct("267776", "PR.0354", 20, 21, 20, 11)
        );

        verify(repository, never()).correctIfUnchanged(any(), any());
    }

    @Test
    void shouldRejectConcurrentChange() {
        when(repository.findByNumber("267776"))
                .thenReturn(Optional.of(pendingEvent()));
        when(repository.correctIfUnchanged(any(), any())).thenReturn(false);

        assertThrows(IllegalStateException.class, () ->
                service.correct("267776", "PR.0354", 20, 15, 20, 11)
        );
    }

    @Test
    void shouldRejectOutdatedReceivedQuantityWithoutUpdating() {
        CourseEvent current = pendingEvent();
        when(repository.findByNumber("267776")).thenReturn(Optional.of(current));

        var exception = assertThrows(IllegalStateException.class, () ->
                service.correct("267776", "PR.0354", 22, 15, 19, 11)
        );

        assertEquals(
                "As quantidades mudaram. Consulte o evento antes de tentar novamente.",
                exception.getMessage()
        );
        verify(repository, never()).correctIfUnchanged(any(), any());
        assertEquals(20, current.getItems().getFirst().getReceivedQuantity());
        assertEquals(11, current.getItems().getFirst().getDistributedQuantity());
    }

    @Test
    void shouldRejectOutdatedDistributedQuantityWithoutUpdating() {
        CourseEvent current = pendingEvent();
        when(repository.findByNumber("267776")).thenReturn(Optional.of(current));

        assertThrows(IllegalStateException.class, () ->
                service.correct("267776", "PR.0354", 20, 15, 20, 10)
        );

        verify(repository, never()).correctIfUnchanged(any(), any());
        assertEquals(11, current.getItems().getFirst().getDistributedQuantity());
        assertEquals(9, current.getItems().getFirst().getReturnQuantity());
    }
}
