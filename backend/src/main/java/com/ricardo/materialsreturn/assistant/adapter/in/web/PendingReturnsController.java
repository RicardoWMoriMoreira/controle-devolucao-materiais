package com.ricardo.materialsreturn.assistant.adapter.in.web;

import com.ricardo.materialsreturn.assistant.application.port.in.QueryPendingReturnsUseCase;
import com.ricardo.materialsreturn.assistant.application.query.PendingReturnsAnswer;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/assistant/pending-returns")
public class PendingReturnsController {

    private final QueryPendingReturnsUseCase query;

    public PendingReturnsController(QueryPendingReturnsUseCase query) {
        this.query = query;
    }

    @GetMapping
    public ResponseEntity<PendingReturnsAnswer> get(
            @RequestParam(required = false) String numberSearch
    ) {
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(query.query(numberSearch));
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ProblemDetail> invalidSearch() {
        return ResponseEntity.badRequest()
                .cacheControl(CacheControl.noStore())
                .body(ProblemDetail.forStatusAndDetail(
                        HttpStatus.BAD_REQUEST,
                        "A pesquisa deve ter no maximo 100 caracteres."
                ));
    }
}
