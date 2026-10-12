package com.ricardo.materialsreturn.events.adapter.in.web;

import com.ricardo.materialsreturn.events.application.port.in.GenerateEventReportUseCase;
import com.ricardo.materialsreturn.events.domain.ReturnStatus;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/reports/events")
public class EventReportController {

    private final GenerateEventReportUseCase useCase;

    public EventReportController(GenerateEventReportUseCase useCase) {
        this.useCase = useCase;
    }

    @GetMapping(produces = MediaType.APPLICATION_PDF_VALUE)
    public ResponseEntity<byte[]> generate(
            @RequestParam(required = false) ReturnStatus status,
            @RequestParam(required = false) String numberSearch
    ) {
        byte[] pdf = numberSearch == null || numberSearch.isBlank()
                ? useCase.generate(status)
                : useCase.generate(status, numberSearch);

        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(
                        HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment()
                                .filename("devolucao-materiais.pdf")
                                .build()
                                .toString()
                )
                .body(pdf);
    }
}
