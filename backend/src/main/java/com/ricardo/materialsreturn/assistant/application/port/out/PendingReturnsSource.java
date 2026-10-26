package com.ricardo.materialsreturn.assistant.application.port.out;

import java.util.List;

public interface PendingReturnsSource {

    List<PendingEvent> findPending(String numberSearch);

    record PendingEvent(
            String eventNumber,
            String courseName,
            List<PendingItem> items
    ) {
        public PendingEvent {
            items = List.copyOf(items);
        }
    }

    record PendingItem(
            String materialCode,
            String description,
            int quantity
    ) {}
}
