package com.ricardo.materialsreturn.identity.application.exception;

public class DuplicateUsernameException extends RuntimeException {

    public DuplicateUsernameException() {
        super("Este login ja esta cadastrado.");
    }
}
