package com.ricardo.materialsreturn.events.application.exception;

public class EventNotFoundException extends RuntimeException {

    public EventNotFoundException() {
        super("Evento nao encontrado.");
    }
}
