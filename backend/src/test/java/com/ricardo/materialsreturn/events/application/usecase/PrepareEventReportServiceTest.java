package com.ricardo.materialsreturn.events.application.usecase;

import com.ricardo.materialsreturn.events.application.port.out.*;
import com.ricardo.materialsreturn.events.domain.*;
import java.util.*;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class PrepareEventReportServiceTest {

    private void configureCatalogForSearch() {
        when(catalog.findCourseName(courseId))
                .thenReturn(Optional.of("Brigada"));
        when(catalog.findMaterialDescriptions(Set.of("PR.0354")))
                .thenReturn(Map.of("PR.0354", "Apostila"));
    }

    @Test
    void shouldSearchByPartialNumberIgnoringCaseAndOuterSpaces() {
        when(events.findAll(null)).thenReturn(List.of(
                event("EVT-300001"), event("EVT-300002"), event("OUTRO-1")
        ));
        configureCatalogForSearch();

        var report = service.prepare(null, " evt-300 ");

        assertEquals(
                List.of("EVT-300001", "EVT-300002"),
                report.stream().map(item -> item.eventNumber()).toList()
        );
    }

    @Test
    void shouldCombineNumberSearchWithStatusSelection() {
        when(events.findAll(ReturnStatus.NAO_ENTREGUE)).thenReturn(List.of(
                event("300001"), event("400001")
        ));
        configureCatalogForSearch();

        var report = service.prepare(ReturnStatus.NAO_ENTREGUE, "300");

        assertEquals(1, report.size());
        assertEquals("300001", report.getFirst().eventNumber());
        verify(events).findAll(ReturnStatus.NAO_ENTREGUE);
    }

    @Test
    void shouldKeepAllSelectedEventsWhenSearchIsBlank() {
        when(events.findAll(null)).thenReturn(List.of(
                event("300001"), event("400001")
        ));
        configureCatalogForSearch();

        assertEquals(2, service.prepare(null, "   ").size());
    }

    @Test
    void shouldAvoidCatalogLookupWhenNumberSearchHasNoMatches() {
        when(events.findAll(ReturnStatus.NAO_ENTREGUE))
                .thenReturn(List.of(event("300001")));

        assertTrue(service.prepare(ReturnStatus.NAO_ENTREGUE, "999").isEmpty());

        verifyNoInteractions(catalog);
    }

    private final EventRepository events = mock(EventRepository.class);
    private final ReportCatalog catalog = mock(ReportCatalog.class);
    private final PrepareEventReportService service =
            new PrepareEventReportService(events, catalog);
    private final UUID courseId = UUID.randomUUID();

    private CourseEvent event(String number) {
        return new CourseEvent(
                number, courseId,
                List.of(new EventItem("PR.0354", 20, 11))
        );
    }

    @Test
    void shouldPrepareFilteredReportWithNamesAndQuantities() {
        when(events.findAll(ReturnStatus.NAO_ENTREGUE))
                .thenReturn(List.of(event("267776")));
        when(catalog.findCourseName(courseId))
                .thenReturn(Optional.of("Brigada de incendio"));
        when(catalog.findMaterialDescriptions(Set.of("PR.0354")))
                .thenReturn(Map.of("PR.0354", "Apostila de combate a incendio"));

        var report = service.prepare(ReturnStatus.NAO_ENTREGUE).getFirst();
        var material = report.materials().getFirst();

        assertEquals("267776", report.eventNumber());
        assertEquals("Brigada de incendio", report.courseName());
        assertEquals(ReturnStatus.NAO_ENTREGUE, report.returnStatus());
        assertEquals("Apostila de combate a incendio", material.description());
        assertEquals(20, material.receivedQuantity());
        assertEquals(11, material.distributedQuantity());
        assertEquals(9, material.returnQuantity());
        verify(events).findAll(ReturnStatus.NAO_ENTREGUE);
    }

    @Test
    void shouldReturnEmptyReportWithoutConsultingCatalog() {
        when(events.findAll(null)).thenReturn(List.of());

        assertTrue(service.prepare(null).isEmpty());

        verifyNoInteractions(catalog);
    }

    @Test
    void shouldConsultSharedCourseOnlyOnce() {
        when(events.findAll(null))
                .thenReturn(List.of(event("267776"), event("267777")));
        when(catalog.findCourseName(courseId))
                .thenReturn(Optional.of("Brigada"));
        when(catalog.findMaterialDescriptions(Set.of("PR.0354")))
                .thenReturn(Map.of("PR.0354", "Apostila"));

        assertEquals(2, service.prepare(null).size());

        verify(catalog, times(1)).findCourseName(courseId);
        verify(catalog, times(1))
                .findMaterialDescriptions(Set.of("PR.0354"));
    }

    @Test
    void shouldRejectMissingMaterialDescription() {
        when(events.findAll(null)).thenReturn(List.of(event("267776")));
        when(catalog.findMaterialDescriptions(Set.of("PR.0354")))
                .thenReturn(Map.of());

        assertThrows(IllegalStateException.class, () ->
                service.prepare(null)
        );
    }

    @Test
    void shouldRejectMissingCourse() {
        when(events.findAll(null)).thenReturn(List.of(event("267776")));
        when(catalog.findMaterialDescriptions(Set.of("PR.0354")))
                .thenReturn(Map.of("PR.0354", "Apostila"));
        when(catalog.findCourseName(courseId)).thenReturn(Optional.empty());

        assertThrows(IllegalStateException.class, () ->
                service.prepare(null)
        );
    }
}
