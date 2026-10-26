package com.ricardo.materialsreturn.assistant.adapter.out.events;

import com.ricardo.materialsreturn.assistant.application.port.out.PendingReturnsSource;
import com.ricardo.materialsreturn.events.application.port.in.PrepareEventReportUseCase;
import com.ricardo.materialsreturn.events.domain.ReturnStatus;
import java.util.List;
import java.util.Objects;
import org.springframework.stereotype.Component;

@Component
public final class EventPendingReturnsAdapter
        implements PendingReturnsSource {

    private final PrepareEventReportUseCase reports;

    public EventPendingReturnsAdapter(PrepareEventReportUseCase reports) {
        this.reports = Objects.requireNonNull(reports);
    }

    @Override
    public List<PendingEvent> findPending(String numberSearch) {
        return reports.prepare(ReturnStatus.NAO_ENTREGUE, numberSearch)
                .stream()
                .filter(event ->
                        event.returnStatus() == ReturnStatus.NAO_ENTREGUE
                )
                .map(event -> new PendingEvent(
                        event.eventNumber(),
                        event.courseName(),
                        event.materials().stream()
                                .map(item -> new PendingItem(
                                        item.code(),
                                        item.description(),
                                        item.returnQuantity()
                                ))
                                .toList()
                ))
                .toList();
    }
}
