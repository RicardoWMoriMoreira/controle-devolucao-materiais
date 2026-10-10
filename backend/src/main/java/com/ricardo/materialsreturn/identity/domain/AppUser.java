package com.ricardo.materialsreturn.identity.domain;

import java.util.Locale;
import java.util.UUID;

public record AppUser(
        UUID id,
        String name,
        String username,
        String passwordHash,
        boolean active
) {

    public AppUser {
        if (id == null) {
            throw new IllegalArgumentException("Informe o identificador do usuario.");
        }

        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Informe o nome do usuario.");
        }
        name = name.strip();
        if (name.length() > 150) {
            throw new IllegalArgumentException("O nome deve ter no maximo 150 caracteres.");
        }

        if (username == null || username.isBlank()) {
            throw new IllegalArgumentException("Informe o login do usuario.");
        }
        username = username.strip().toLowerCase(Locale.ROOT);
        if (!username.matches("[a-z0-9._-]{3,50}")) {
            throw new IllegalArgumentException(
                    "O login deve ter de 3 a 50 caracteres: letras, numeros, ponto, hifen ou sublinhado."
            );
        }

        if (passwordHash == null || passwordHash.isBlank()) {
            throw new IllegalArgumentException("Informe o hash da senha.");
        }
    }
}
