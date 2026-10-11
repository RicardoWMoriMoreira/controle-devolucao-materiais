package com.ricardo.materialsreturn.identity.adapter.out.persistence;

import com.ricardo.materialsreturn.identity.application.port.out.UserRepository;
import com.ricardo.materialsreturn.identity.domain.AppUser;
import jakarta.persistence.EntityManager;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class UserPersistenceAdapterTest {

    @Autowired
    private UserRepository users;

    @Autowired
    private PasswordEncoder encoder;

    @Autowired
    private EntityManager entityManager;

    @Test
    void shouldPersistUserWithProtectedPassword() {
        String username = "it-" + UUID.randomUUID();
        String password = "senha-ficticia-para-teste";
        String hash = encoder.encode(password);
        UUID id = UUID.randomUUID();

        users.save(new AppUser(id, "Usuario de teste", username, hash, true));
        entityManager.clear();

        var restored = users.findByUsername(username).orElseThrow();

        assertEquals(id, restored.id());
        assertEquals("Usuario de teste", restored.name());
        assertTrue(restored.active());
        assertEquals(hash, restored.passwordHash());
        assertNotEquals(password, restored.passwordHash());
        assertTrue(encoder.matches(password, restored.passwordHash()));
    }

    @Test
    void shouldRestoreInactiveUser() {
        String username = "it-" + UUID.randomUUID();

        users.save(new AppUser(
                UUID.randomUUID(), "Usuario inativo",
                username, encoder.encode("senha-ficticia-para-teste"), false
        ));
        entityManager.clear();

        assertFalse(users.findByUsername(username).orElseThrow().active());
    }

    @Test
    void shouldRejectDuplicateUsernameInDatabase() {
        String username = "it-" + UUID.randomUUID();
        String hash = encoder.encode("senha-ficticia-para-teste");

        users.save(new AppUser(
                UUID.randomUUID(), "Primeiro usuario", username, hash, true
        ));
        entityManager.clear();

        assertThrows(DataIntegrityViolationException.class, () ->
                users.save(new AppUser(
                        UUID.randomUUID(), "Segundo usuario", username, hash, true
                ))
        );
    }
}
