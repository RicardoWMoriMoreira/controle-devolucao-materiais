package com.ricardo.materialsreturn.events.application.usecase;

import com.ricardo.materialsreturn.events.application.exception.DuplicateEventNumberException;
import com.ricardo.materialsreturn.events.application.port.out.CourseCatalog;
import com.ricardo.materialsreturn.events.application.port.out.EventRepository;
import com.ricardo.materialsreturn.events.domain.CourseEvent;
import com.ricardo.materialsreturn.events.domain.EventItem;
import com.ricardo.materialsreturn.events.domain.ReturnStatus;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class RegisterEventServiceTest {

    private final EventRepository repository = mock(EventRepository.class);
    private final CourseCatalog catalog = mock(CourseCatalog.class);
    private final RegisterEventService service =
            new RegisterEventService(repository, catalog);
    private final UUID courseId = UUID.randomUUID();

    private void configureCourse() {
        when(catalog.findById(courseId)).thenReturn(Optional.of(
                new CourseCatalog.CourseComposition(
                        courseId, List.of("PR.0354", "SN.0201", "MA.0037"), List.of(), true
                )
        ));
    }

    @Test
    void shouldSaveEventWithIncompleteDistributionToStudents() {
        configureCourse();

        CourseEvent event = service.register(
                " 267776 ", courseId,
                List.of(
                        new EventItem("PR.0354", 20, 11),
                        new EventItem("SN.0201", 0, 0),
                        new EventItem("MA.0037", 20, 11)
                )
        );

        assertEquals("267776", event.getNumber());
        assertEquals(ReturnStatus.NAO_ENTREGUE, event.getReturnStatus());
        assertEquals(9, event.getItems().getFirst().getReturnQuantity());
        verify(repository).existsByNumber("267776");
        verify(repository).save(event);
    }

    @Test
    void shouldRejectDuplicateNumber() {
        when(repository.existsByNumber("267776")).thenReturn(true);

        assertThrows(DuplicateEventNumberException.class, () ->
                service.register(
                        "267776", courseId,
                        List.of(new EventItem("PR.0354", 20, 11))
                )
        );

        verify(repository, never()).save(any(CourseEvent.class));
        verifyNoInteractions(catalog);
    }

    @Test
    void shouldRejectMissingCourse() {
        when(catalog.findById(courseId)).thenReturn(Optional.empty());

        assertThrows(IllegalArgumentException.class, () ->
                service.register(
                        "267776", courseId,
                        List.of(new EventItem("PR.0354", 20, 11))
                )
        );

        verify(repository, never()).save(any(CourseEvent.class));
    }

    @Test
    void shouldRejectMissingMaterialFromComposition() {
        configureCourse();

        assertThrows(IllegalArgumentException.class, () ->
                service.register(
                        "267776", courseId,
                        List.of(new EventItem("PR.0354", 20, 11))
                )
        );

        verify(repository, never()).save(any(CourseEvent.class));
    }

    @Test
    void shouldRejectMaterialOutsideComposition() {
        configureCourse();

        assertThrows(IllegalArgumentException.class, () ->
                service.register(
                        "267776", courseId,
                        List.of(
                                new EventItem("PR.0354", 20, 11),
                                new EventItem("SN.0201", 0, 0),
                                new EventItem("MA.0037", 20, 11),
                                new EventItem("EXTRA", 1, 0)
                        )
                )
        );

        verify(repository, never()).save(any(CourseEvent.class));
    }

    @Test
    void shouldRejectUnavailableMaterialWithoutSaving() {
        when(catalog.findById(courseId)).thenReturn(Optional.of(
                new CourseCatalog.CourseComposition(
                        courseId,
                        List.of("PR.0354", "SN.0201", "MA.0037"),
                        List.of("SN.0201"), true
                )
        ));

        var exception = assertThrows(IllegalArgumentException.class, () ->
                service.register(
                        "267776", courseId,
                        List.of(
                                new EventItem("PR.0354", 20, 11),
                                new EventItem("SN.0201", 0, 0),
                                new EventItem("MA.0037", 20, 11)
                        )
                )
        );

        assertTrue(exception.getMessage().contains("SN.0201"));
        assertTrue(exception.getMessage().contains("Atualize a composicao"));
        verify(repository, never()).save(any(CourseEvent.class));
    }

    @Test
    void shouldRejectInactiveCourseWithoutSaving() {
        when(catalog.findById(courseId)).thenReturn(Optional.of(
                new CourseCatalog.CourseComposition(
                        courseId, List.of("PR.0354"), List.of(), false
                )
        ));

        var exception = assertThrows(IllegalArgumentException.class, () ->
                service.register(
                        "267776", courseId,
                        List.of(new EventItem("PR.0354", 20, 11))
                )
        );

        assertEquals(
                "Curso inativo. Selecione um curso ativo.",
                exception.getMessage()
        );
        verify(repository, never()).save(any(CourseEvent.class));
    }
}
