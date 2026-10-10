package com.ricardo.materialsreturn.identity.application.usecase;

import com.ricardo.materialsreturn.identity.application.exception.DuplicateUsernameException;
import com.ricardo.materialsreturn.identity.application.port.in.RegisterUserUseCase;
import com.ricardo.materialsreturn.identity.application.port.out.PasswordHasher;
import com.ricardo.materialsreturn.identity.application.port.out.UserRepository;
import com.ricardo.materialsreturn.identity.domain.AppUser;
import java.util.UUID;

public class RegisterUserService implements RegisterUserUseCase {

    private final UserRepository users;
    private final PasswordHasher passwords;

    public RegisterUserService(UserRepository users, PasswordHasher passwords) {
        this.users = users;
        this.passwords = passwords;
    }

    @Override
    public RegisteredUser register(
            String name, String username, String rawPassword
    ) {
        if (rawPassword == null || rawPassword.isBlank()
                || rawPassword.length() < 12 || rawPassword.length() > 128) {
            throw new IllegalArgumentException(
                    "A senha deve ter de 12 a 128 caracteres."
            );
        }

        AppUser user = new AppUser(
                UUID.randomUUID(),
                name,
                username,
                passwords.hash(rawPassword),
                true
        );

        if (users.findByUsername(user.username()).isPresent()) {
            throw new DuplicateUsernameException();
        }

        users.save(user);

        return new RegisteredUser(
                user.id(), user.name(), user.username(), user.active()
        );
    }
}
