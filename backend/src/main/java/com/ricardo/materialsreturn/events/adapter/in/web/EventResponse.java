package com.ricardo.materialsreturn.events.adapter.in.web;

import com.ricardo.materialsreturn.events.domain.CourseEvent;
import com.ricardo.materialsreturn.events.domain.ReturnStatus;
import java.util.List;
import java.util.UUID;

public record EventResponse(
        String number,
        UUID courseId,
        ReturnStatus returnStatus,
        List<EventItemResponse> items
) {

    public static EventResponse from(CourseEvent event) {
        return new EventResponse(
                event.getNumber(),
                event.getCourseId(),
                event.getReturnStatus(),
                event.getItems().stream()
                        .map(EventItemResponse::from)
                        .toList()
        );
    }
}
