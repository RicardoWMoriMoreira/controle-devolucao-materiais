package com.ricardo.materialsreturn.identity.domain;

import java.util.UUID;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class AppUserTest {

    private AppUser user(UUID id, String name, String username, String hash) {
        return new AppUser(id, name, username, hash, true);
    }

    @Test
    void shouldNormalizeNameAndUsername() {
        var user = user(UUID.randomUUID(), " Ricardo ", " RICARDO ", "hash");

        assertEquals("Ricardo", user.name());
        assertEquals("ricardo", user.username());
        assertTrue(user.active());
    }

    @Test
    void shouldRejectMissingId() {
        assertThrows(IllegalArgumentException.class,
                () -> user(null, "Ricardo", "ricardo", "hash"));
    }

    @Test
    void shouldRejectBlankName() {
        assertThrows(IllegalArgumentException.class,
                () -> user(UUID.randomUUID(), " ", "ricardo", "hash"));
    }

    @Test
    void shouldRejectLongName() {
        assertThrows(IllegalArgumentException.class,
                () -> user(UUID.randomUUID(), "a".repeat(151), "ricardo", "hash"));
    }

    @Test
    void shouldRejectInvalidUsernames() {
        for (String username : new String[]{
                "", "ab", "a".repeat(51), "ricardo moreira", "ricardo@email"
        }) {
            assertThrows(IllegalArgumentException.class,
                    () -> user(UUID.randomUUID(), "Ricardo", username, "hash"));
        }
    }

    @Test
    void shouldRejectMissingPasswordHash() {
        assertThrows(IllegalArgumentException.class,
                () -> user(UUID.randomUUID(), "Ricardo", "ricardo", null));
        assertThrows(IllegalArgumentException.class,
                () -> user(UUID.randomUUID(), "Ricardo", "ricardo", " "));
    }
}
