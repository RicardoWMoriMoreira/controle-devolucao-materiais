package com.ricardo.materialsreturn.events.application.port.in;

import com.ricardo.materialsreturn.events.domain.CourseEvent;
import com.ricardo.materialsreturn.events.domain.EventItem;
import java.util.List;
import java.util.UUID;

public interface RegisterEventUseCase {

    CourseEvent register(
            String number,
            UUID courseId,
            List<EventItem> items
    );
}
