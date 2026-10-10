package com.ricardo.materialsreturn.identity.adapter.out.security;

import com.ricardo.materialsreturn.identity.application.port.out.UserRepository;
import com.ricardo.materialsreturn.identity.domain.AppUser;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.userdetails.UsernameNotFoundException;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class DatabaseUserDetailsServiceTest {

    private final UserRepository users = mock(UserRepository.class);
    private final DatabaseUserDetailsService service =
            new DatabaseUserDetailsService(users);

    @Test
    void shouldLoadUserWithNormalizedLogin() {
        when(users.findByUsername("ricardo")).thenReturn(Optional.of(
                new AppUser(
                        UUID.randomUUID(), "Ricardo", "ricardo", "stored-hash", true
                )
        ));

        var details = service.loadUserByUsername(" RICARDO ");

        assertEquals("ricardo", details.getUsername());
        assertEquals("stored-hash", details.getPassword());
        assertTrue(details.isEnabled());
        assertTrue(details.getAuthorities().stream()
                .anyMatch(authority -> authority.getAuthority().equals("ROLE_USER")));
    }

    @Test
    void shouldRejectUnknownUser() {
        when(users.findByUsername("desconhecido")).thenReturn(Optional.empty());

        assertThrows(UsernameNotFoundException.class,
                () -> service.loadUserByUsername("desconhecido"));
    }

    @Test
    void shouldMarkInactiveUserAsDisabled() {
        when(users.findByUsername("ricardo")).thenReturn(Optional.of(
                new AppUser(
                        UUID.randomUUID(), "Ricardo", "ricardo", "stored-hash", false
                )
        ));

        assertFalse(service.loadUserByUsername("ricardo").isEnabled());
    }

    @Test
    void shouldRejectMissingLoginBeforeQueryingRepository() {
        assertThrows(UsernameNotFoundException.class,
                () -> service.loadUserByUsername(null));
        assertThrows(UsernameNotFoundException.class,
                () -> service.loadUserByUsername(" "));

        verifyNoInteractions(users);
    }
}
