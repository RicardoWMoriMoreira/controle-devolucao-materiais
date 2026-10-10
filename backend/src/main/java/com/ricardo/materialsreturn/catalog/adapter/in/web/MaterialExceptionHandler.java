package com.ricardo.materialsreturn.catalog.adapter.in.web;

import com.ricardo.materialsreturn.catalog.application.exception.DuplicateMaterialCodeException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice(assignableTypes = MaterialController.class)
public class MaterialExceptionHandler {

    @ExceptionHandler(DuplicateMaterialCodeException.class)
    public ProblemDetail handleDuplicate(DuplicateMaterialCodeException exception) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(
                HttpStatus.CONFLICT, exception.getMessage()
        );
        problem.setTitle("Codigo de material duplicado");
        return problem;
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ProblemDetail handleValidation(MethodArgumentNotValidException exception) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(
                HttpStatus.BAD_REQUEST,
                "Confira os campos informados."
        );
        problem.setTitle("Dados invalidos");

        var errors = exception.getBindingResult()
                .getFieldErrors()
                .stream()
                .map(error -> new FieldErrorResponse(
                        error.getField(),
                        error.getDefaultMessage()
                ))
                .toList();

        problem.setProperty("errors", errors);
        return problem;
    }

    public record FieldErrorResponse(String field, String message) {}
}
