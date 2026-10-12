package com.ricardo.materialsreturn.events.application.usecase;

import com.ricardo.materialsreturn.events.application.port.in.PrepareEventReportUseCase;
import com.ricardo.materialsreturn.events.application.port.out.EventRepository;
import com.ricardo.materialsreturn.events.application.port.out.ReportCatalog;
import com.ricardo.materialsreturn.events.application.report.EventReportData;
import com.ricardo.materialsreturn.events.domain.ReturnStatus;
import java.util.HashMap;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import java.util.stream.Collectors;

public final class PrepareEventReportService implements PrepareEventReportUseCase {

    private final EventRepository events;
    private final ReportCatalog catalog;

    public PrepareEventReportService(
            EventRepository events,
            ReportCatalog catalog
    ) {
        this.events = Objects.requireNonNull(events);
        this.catalog = Objects.requireNonNull(catalog);
    }

    @Override
    public List<EventReportData> prepare(ReturnStatus status) {
        return prepare(status, null);
    }

    @Override
    public List<EventReportData> prepare(ReturnStatus status, String numberSearch) {
        String searchedNumber = numberSearch == null
                ? ""
                : numberSearch.strip().toLowerCase(java.util.Locale.ROOT);

        var selectedEvents = events.findAll(status).stream()
                .filter(event -> event.getNumber()
                        .toLowerCase(java.util.Locale.ROOT)
                        .contains(searchedNumber))
                .toList();

        if (selectedEvents.isEmpty()) {
            return List.of();
        }

        var codes = selectedEvents.stream()
                .flatMap(event -> event.getItems().stream())
                .map(item -> item.getMaterialCode())
                .collect(Collectors.toSet());

        var descriptions = catalog.findMaterialDescriptions(codes);

        for (String code : codes) {
            if (descriptions.get(code) == null) {
                throw new IllegalStateException(
                        "Descricao de material nao encontrada: " + code
                );
            }
        }

        var courseNames = new HashMap<UUID, String>();

        return selectedEvents.stream().map(event -> {
            String courseName = courseNames.computeIfAbsent(
                    event.getCourseId(),
                    id -> catalog.findCourseName(id).orElseThrow(() ->
                            new IllegalStateException("Curso do evento nao encontrado.")
                    )
            );

            var materials = event.getItems().stream()
                    .map(item -> new EventReportData.MaterialReportData(
                            item.getMaterialCode(),
                            descriptions.get(item.getMaterialCode()),
                            item.getReceivedQuantity(),
                            item.getDistributedQuantity(),
                            item.getReturnQuantity()
                    ))
                    .toList();

            return new EventReportData(
                    event.getNumber(),
                    courseName,
                    event.getReturnStatus(),
                    materials
            );
        }).toList();
    }
}
