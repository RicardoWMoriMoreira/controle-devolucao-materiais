package com.ricardo.materialsreturn.events.application.port.in;

import com.ricardo.materialsreturn.events.domain.CourseEvent;

public interface ConfirmEventReturnUseCase {

    CourseEvent confirm(String number);
}
