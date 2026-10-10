package com.ricardo.materialsreturn.identity.adapter.out.security;

import com.ricardo.materialsreturn.configuration.IdentityConfiguration;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class SpringPasswordHasherTest {

    @Test
    void shouldProtectPasswordAndVerifyCredentials() {
        var encoder = new IdentityConfiguration().passwordEncoder();
        var hasher = new SpringPasswordHasher(encoder);
        String password = "senha-ficticia-para-teste";

        String firstHash = hasher.hash(password);
        String secondHash = hasher.hash(password);

        assertNotEquals(password, firstHash);
        assertNotEquals(firstHash, secondHash);
        assertTrue(firstHash.startsWith("{pbkdf2-sha256-v1}"));

        assertTrue(encoder.matches(password, firstHash));
        assertTrue(encoder.matches(password, secondHash));
        assertFalse(encoder.matches("outra-senha-ficticia", firstHash));
    }
}
