package com.ricardo.materialsreturn.configuration;

import com.ricardo.materialsreturn.identity.application.port.in.RegisterUserUseCase;
import com.ricardo.materialsreturn.identity.application.port.out.UserRepository;
import java.util.Locale;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;

@Configuration
@ConditionalOnProperty(
        name = "identity.bootstrap.enabled",
        havingValue = "true"
)
public class InitialUserConfiguration {

    @Bean
    public CommandLineRunner createInitialUser(
            RegisterUserUseCase registration,
            UserRepository users,
            Environment environment
    ) {
        return args -> {
            String username = environment
                    .getRequiredProperty("INITIAL_USER_USERNAME")
                    .strip()
                    .toLowerCase(Locale.ROOT);

            if (users.findByUsername(username).isPresent()) {
                System.out.println("Usuario inicial ja cadastrado.");
                return;
            }

            registration.register(
                    environment.getRequiredProperty("INITIAL_USER_NAME"),
                    username,
                    environment.getRequiredProperty("INITIAL_USER_PASSWORD")
            );

            System.out.println("Usuario inicial cadastrado.");
        };
    }
}
