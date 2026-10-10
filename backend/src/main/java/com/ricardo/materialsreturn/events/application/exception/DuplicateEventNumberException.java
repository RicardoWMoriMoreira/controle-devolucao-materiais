package com.ricardo.materialsreturn.events.application.exception;

public class DuplicateEventNumberException extends RuntimeException {

    public DuplicateEventNumberException() {
        super("Ja existe um evento com esse numero.");
    }
}
