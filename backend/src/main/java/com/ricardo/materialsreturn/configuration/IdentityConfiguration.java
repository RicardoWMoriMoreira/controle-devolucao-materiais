package com.ricardo.materialsreturn.configuration;

import com.ricardo.materialsreturn.identity.application.port.in.RegisterUserUseCase;
import com.ricardo.materialsreturn.identity.application.port.out.PasswordHasher;
import com.ricardo.materialsreturn.identity.application.port.out.UserRepository;
import com.ricardo.materialsreturn.identity.application.usecase.RegisterUserService;
import java.util.Map;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.DelegatingPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.crypto.password.Pbkdf2PasswordEncoder;

@Configuration
public class IdentityConfiguration {

    @Bean
    public RegisterUserUseCase registerUserUseCase(
            UserRepository users,
            PasswordHasher passwords
    ) {
        return new RegisterUserService(users, passwords);
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        String algorithmId = "pbkdf2-sha256-v1";

        var encoder = new Pbkdf2PasswordEncoder(
                "", 16, 600_000,
                Pbkdf2PasswordEncoder.SecretKeyFactoryAlgorithm.PBKDF2WithHmacSHA256
        );

        return new DelegatingPasswordEncoder(
                algorithmId, Map.of(algorithmId, encoder)
        );
    }
}
