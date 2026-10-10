package com.ricardo.materialsreturn.identity.application.usecase;

import com.ricardo.materialsreturn.identity.application.exception.DuplicateUsernameException;
import com.ricardo.materialsreturn.identity.application.port.out.PasswordHasher;
import com.ricardo.materialsreturn.identity.application.port.out.UserRepository;
import com.ricardo.materialsreturn.identity.domain.AppUser;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class RegisterUserServiceTest {

    private final UserRepository users = mock(UserRepository.class);
    private final PasswordHasher passwords = mock(PasswordHasher.class);
    private final RegisterUserService service =
            new RegisterUserService(users, passwords);

    @Test
    void shouldSaveUserWithHashAndNormalizedLogin() {
        String password = "senha-ficticia-para-teste";
        when(passwords.hash(password)).thenReturn("protected-hash");
        when(users.findByUsername("ricardo")).thenReturn(Optional.empty());

        var result = service.register(" Ricardo ", " RICARDO ", password);

        var saved = ArgumentCaptor.forClass(AppUser.class);
        verify(users).save(saved.capture());

        assertEquals("protected-hash", saved.getValue().passwordHash());
        assertNotEquals(password, saved.getValue().passwordHash());
        assertEquals("ricardo", saved.getValue().username());
        assertEquals("Ricardo", result.name());
        assertEquals(saved.getValue().id(), result.id());
        assertTrue(result.active());
    }

    @Test
    void shouldRejectDuplicateLogin() {
        when(passwords.hash(anyString())).thenReturn("protected-hash");
        when(users.findByUsername("ricardo")).thenReturn(Optional.of(
                new AppUser(
                        UUID.randomUUID(), "Ricardo", "ricardo", "existing-hash", true
                )
        ));

        assertThrows(DuplicateUsernameException.class,
                () -> service.register(
                        "Ricardo", "RICARDO", "senha-ficticia-para-teste"
                ));

        verify(users, never()).save(any());
    }

    @Test
    void shouldRejectInvalidPasswordsBeforeUsingAdapters() {
        for (String password : new String[]{
                null, "", " ".repeat(12), "curta", "a".repeat(129)
        }) {
            assertThrows(IllegalArgumentException.class,
                    () -> service.register("Ricardo", "ricardo", password));
        }

        verifyNoInteractions(users, passwords);
    }
}
