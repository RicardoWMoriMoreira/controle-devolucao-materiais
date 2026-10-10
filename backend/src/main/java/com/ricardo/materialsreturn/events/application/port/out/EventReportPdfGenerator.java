package com.ricardo.materialsreturn.events.application.port.out;

import com.ricardo.materialsreturn.events.application.report.EventReportData;
import java.util.List;

public interface EventReportPdfGenerator {

    byte[] generate(List<EventReportData> events);
}
