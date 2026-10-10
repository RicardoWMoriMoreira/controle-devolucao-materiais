package com.ricardo.materialsreturn.events.application.port.in;

import com.ricardo.materialsreturn.events.domain.CourseEvent;
import com.ricardo.materialsreturn.events.domain.ReturnStatus;
import java.util.List;

public interface ListEventsUseCase {

    List<CourseEvent> list(ReturnStatus status);
}
