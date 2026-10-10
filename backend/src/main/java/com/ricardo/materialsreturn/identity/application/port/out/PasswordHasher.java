package com.ricardo.materialsreturn.identity.application.port.out;

public interface PasswordHasher {

    String hash(String rawPassword);
}
