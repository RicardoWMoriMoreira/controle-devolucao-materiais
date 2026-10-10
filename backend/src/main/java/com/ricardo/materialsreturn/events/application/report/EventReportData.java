package com.ricardo.materialsreturn.events.application.report;

import com.ricardo.materialsreturn.events.domain.ReturnStatus;
import java.util.List;

public record EventReportData(
        String eventNumber,
        String courseName,
        ReturnStatus returnStatus,
        List<MaterialReportData> materials
) {

    public EventReportData {
        materials = List.copyOf(materials);
    }

    public record MaterialReportData(
            String code,
            String description,
            int receivedQuantity,
            int distributedQuantity,
            int returnQuantity
    ) {}
}
