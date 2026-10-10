package com.ricardo.materialsreturn.catalog.application.exception;

public class DuplicateMaterialCodeException extends RuntimeException {

    public DuplicateMaterialCodeException() {
        super("Ja existe um material com esse codigo.");
    }
}
