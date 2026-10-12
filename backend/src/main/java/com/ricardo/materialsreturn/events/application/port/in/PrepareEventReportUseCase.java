package com.ricardo.materialsreturn.events.application.port.in;

import com.ricardo.materialsreturn.events.application.report.EventReportData;
import com.ricardo.materialsreturn.events.domain.ReturnStatus;
import java.util.List;

public interface PrepareEventReportUseCase {

    List<EventReportData> prepare(ReturnStatus status);

    List<EventReportData> prepare(ReturnStatus status, String numberSearch);
}
