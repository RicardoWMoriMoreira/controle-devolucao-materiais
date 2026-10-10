package com.ricardo.materialsreturn.catalog.application.exception;

public class MaterialNotFoundException extends RuntimeException {

    public MaterialNotFoundException() {
        super("Material nao encontrado.");
    }
}
