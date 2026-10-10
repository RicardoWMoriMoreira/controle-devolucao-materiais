package com.ricardo.materialsreturn.events.application.port.in;

import com.ricardo.materialsreturn.events.domain.CourseEvent;
import java.util.Optional;

public interface FindEventUseCase {

    Optional<CourseEvent> findByNumber(String number);
}
