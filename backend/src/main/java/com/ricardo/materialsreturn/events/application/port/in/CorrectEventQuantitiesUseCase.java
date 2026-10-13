package com.ricardo.materialsreturn.events.application.port.in;

import com.ricardo.materialsreturn.events.domain.CourseEvent;

public interface CorrectEventQuantitiesUseCase {

    CourseEvent correct(
            String number,
            String materialCode,
            int receivedQuantity,
            int distributedQuantity,
            int expectedReceivedQuantity,
            int expectedDistributedQuantity
    );
}
