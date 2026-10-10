package com.ricardo.materialsreturn.catalog.application.exception;

public class CourseNotFoundException extends RuntimeException {

    public CourseNotFoundException() {
        super("Curso nao encontrado.");
    }
}
