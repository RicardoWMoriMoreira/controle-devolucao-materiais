package com.ricardo.materialsreturn.events.application.port.in;

import com.ricardo.materialsreturn.events.domain.ReturnStatus;

public interface GenerateEventReportUseCase {

    byte[] generate(ReturnStatus status);

    byte[] generate(ReturnStatus status, String numberSearch);
}
