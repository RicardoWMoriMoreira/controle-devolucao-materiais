package com.ricardo.materialsreturn.events.application.port.out;

import com.ricardo.materialsreturn.events.domain.CourseEvent;

public interface EventRepository {

    boolean existsByNumber(String number);

    void save(CourseEvent event);
}
