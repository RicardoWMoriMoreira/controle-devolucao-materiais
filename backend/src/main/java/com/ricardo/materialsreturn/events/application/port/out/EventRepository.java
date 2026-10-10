package com.ricardo.materialsreturn.events.application.port.out;

import com.ricardo.materialsreturn.events.domain.CourseEvent;
import java.util.Optional;

public interface EventRepository {

    boolean existsByNumber(String number);

    void save(CourseEvent event);

    Optional<CourseEvent> findByNumber(String number);
}
