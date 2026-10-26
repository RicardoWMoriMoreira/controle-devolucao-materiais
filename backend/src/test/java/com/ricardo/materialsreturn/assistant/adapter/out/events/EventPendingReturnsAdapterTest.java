package com.ricardo.materialsreturn.assistant.adapter.out.events;

import com.ricardo.materialsreturn.events.application.port.in.PrepareEventReportUseCase;
import com.ricardo.materialsreturn.events.application.report.EventReportData;
import com.ricardo.materialsreturn.events.application.report.EventReportData.MaterialReportData;
import com.ricardo.materialsreturn.events.domain.ReturnStatus;
import java.util.List;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class EventPendingReturnsAdapterTest {

    @Test
    void shouldRequestPendingEventsAndMapReturnedBalance() {
        var reports = mock(PrepareEventReportUseCase.class);

        when(reports.prepare(ReturnStatus.NAO_ENTREGUE, "01"))
                .thenReturn(List.of(
                        new EventReportData(
                                "01",
                                "Curso",
                                ReturnStatus.NAO_ENTREGUE,
                                List.of(new MaterialReportData(
                                        "M", "Kit", 10, 7, 3
                                ))
                        )
                ));

        var result = new EventPendingReturnsAdapter(reports)
                .findPending("01");

        assertEquals(1, result.size());
        assertEquals("01", result.get(0).eventNumber());
        assertEquals("Curso", result.get(0).courseName());
        assertEquals("M", result.get(0).items().get(0).materialCode());
        assertEquals(3, result.get(0).items().get(0).quantity());

        verify(reports).prepare(ReturnStatus.NAO_ENTREGUE, "01");
        verifyNoMoreInteractions(reports);
    }

    @Test
    void shouldExcludeDeliveredEventsEvenIfSourceReturnsThem() {
        var reports = mock(PrepareEventReportUseCase.class);

        when(reports.prepare(ReturnStatus.NAO_ENTREGUE, ""))
                .thenReturn(List.of(
                        new EventReportData(
                                "01",
                                "Curso",
                                ReturnStatus.ENTREGUE,
                                List.of(new MaterialReportData(
                                        "M", "Kit", 10, 7, 3
                                ))
                        )
                ));

        var result = new EventPendingReturnsAdapter(reports)
                .findPending("");

        assertTrue(result.isEmpty());
    }
}
