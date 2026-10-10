package com.ricardo.materialsreturn.identity.adapter.out.security;

import com.ricardo.materialsreturn.identity.application.port.out.UserRepository;
import java.util.Locale;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Component;

@Component
public class DatabaseUserDetailsService implements UserDetailsService {

    private final UserRepository users;

    public DatabaseUserDetailsService(UserRepository users) {
        this.users = users;
    }

    @Override
    public UserDetails loadUserByUsername(String username) {
        if (username == null || username.isBlank()) {
            throw new UsernameNotFoundException("Credenciais invalidas.");
        }

        String normalized = username.strip().toLowerCase(Locale.ROOT);

        var user = users.findByUsername(normalized)
                .orElseThrow(() ->
                        new UsernameNotFoundException("Credenciais invalidas.")
                );

        return User.withUsername(user.username())
                .password(user.passwordHash())
                .authorities("ROLE_USER")
                .disabled(!user.active())
                .build();
    }
}
