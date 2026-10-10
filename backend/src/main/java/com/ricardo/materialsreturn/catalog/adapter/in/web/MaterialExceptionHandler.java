package com.ricardo.materialsreturn.catalog.adapter.in.web;

import com.ricardo.materialsreturn.catalog.application.exception.DuplicateMaterialCodeException;
import com.ricardo.materialsreturn.catalog.application.exception.MaterialNotFoundException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice(assignableTypes = MaterialController.class)
public class MaterialExceptionHandler {

    @ExceptionHandler(DuplicateMaterialCodeException.class)
    public ProblemDetail handleDuplicate(DuplicateMaterialCodeException exception) {
        return problem(
                HttpStatus.CONFLICT, "Codigo de material duplicado",
                exception.getMessage()
        );
    }

    @ExceptionHandler(MaterialNotFoundException.class)
    public ProblemDetail handleNotFound(MaterialNotFoundException exception) {
        return problem(
                HttpStatus.NOT_FOUND, "Material nao encontrado",
                exception.getMessage()
        );
    }

    @ExceptionHandler(IllegalStateException.class)
    public ProblemDetail handleConflict(IllegalStateException exception) {
        return problem(
                HttpStatus.CONFLICT, "Operacao nao permitida",
                exception.getMessage()
        );
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ProblemDetail handleInvalid(IllegalArgumentException exception) {
        return problem(
                HttpStatus.BAD_REQUEST, "Dados invalidos",
                exception.getMessage()
        );
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ProblemDetail handleValidation(MethodArgumentNotValidException exception) {
        ProblemDetail problem = problem(
                HttpStatus.BAD_REQUEST, "Dados invalidos",
                "Confira os campos informados."
        );

        var errors = exception.getBindingResult().getFieldErrors().stream()
                .map(error -> new FieldErrorResponse(
                        error.getField(), error.getDefaultMessage()
                ))
                .toList();

        problem.setProperty("errors", errors);
        return problem;
    }

    private ProblemDetail problem(
            HttpStatus status, String title, String detail
    ) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, detail);
        problem.setTitle(title);
        return problem;
    }

    public record FieldErrorResponse(String field, String message) {}
}
