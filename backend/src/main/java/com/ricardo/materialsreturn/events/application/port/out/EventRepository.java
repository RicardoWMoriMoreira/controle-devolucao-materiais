package com.ricardo.materialsreturn.events.application.port.out;

import com.ricardo.materialsreturn.events.domain.CourseEvent;
import com.ricardo.materialsreturn.events.domain.ReturnStatus;
import java.util.List;
import java.util.Optional;

public interface EventRepository {

    boolean existsByNumber(String number);

    void save(CourseEvent event);

    Optional<CourseEvent> findByNumber(String number);

    List<CourseEvent> findAll(ReturnStatus status);

    boolean confirmReturnIfPending(String number);

    boolean reopenReturnIfDelivered(String number);

    boolean correctIfUnchanged(CourseEvent original, CourseEvent corrected);
}
