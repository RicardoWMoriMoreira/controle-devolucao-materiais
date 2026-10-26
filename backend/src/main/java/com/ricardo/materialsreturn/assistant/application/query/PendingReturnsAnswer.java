package com.ricardo.materialsreturn.assistant.application.query;

import com.ricardo.materialsreturn.assistant.application.port.out.PendingReturnsSource.PendingEvent;
import java.time.Instant;
import java.util.List;

public record PendingReturnsAnswer(
        Instant generatedAt,
        String numberSearch,
        int pendingEventCount,
        List<PendingEvent> events,
        List<MaterialTotal> materialTotals
) {
    public PendingReturnsAnswer {
        events = List.copyOf(events);
        materialTotals = List.copyOf(materialTotals);
    }

    public record MaterialTotal(
            String materialCode,
            String description,
            long quantity
    ) {}
}
