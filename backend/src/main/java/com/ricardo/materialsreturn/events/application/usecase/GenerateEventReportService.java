package com.ricardo.materialsreturn.events.application.usecase;

import com.ricardo.materialsreturn.events.application.port.in.GenerateEventReportUseCase;
import com.ricardo.materialsreturn.events.application.port.in.PrepareEventReportUseCase;
import com.ricardo.materialsreturn.events.application.port.out.EventReportPdfGenerator;
import com.ricardo.materialsreturn.events.domain.ReturnStatus;
import java.util.Objects;

public final class GenerateEventReportService implements GenerateEventReportUseCase {

    private final PrepareEventReportUseCase preparation;
    private final EventReportPdfGenerator generator;

    public GenerateEventReportService(
            PrepareEventReportUseCase preparation,
            EventReportPdfGenerator generator
    ) {
        this.preparation = Objects.requireNonNull(preparation);
        this.generator = Objects.requireNonNull(generator);
    }

    @Override
    public byte[] generate(ReturnStatus status) {
        var reportData = preparation.prepare(status);
        return generator.generate(reportData);
    }

    @Override
    public byte[] generate(ReturnStatus status, String numberSearch) {
        var reportData = preparation.prepare(status, numberSearch);
        return generator.generate(reportData);
    }
}
