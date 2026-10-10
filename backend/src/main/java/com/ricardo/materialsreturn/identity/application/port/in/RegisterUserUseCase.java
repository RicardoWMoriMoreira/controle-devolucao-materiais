package com.ricardo.materialsreturn.identity.application.port.in;

import java.util.UUID;

public interface RegisterUserUseCase {

    RegisteredUser register(String name, String username, String rawPassword);

    record RegisteredUser(
            UUID id,
            String name,
            String username,
            boolean active
    ) {}
}
