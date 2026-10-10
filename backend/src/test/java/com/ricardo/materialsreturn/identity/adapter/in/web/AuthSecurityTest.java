package com.ricardo.materialsreturn.identity.adapter.in.web;

import com.ricardo.materialsreturn.configuration.IdentityConfiguration;
import com.ricardo.materialsreturn.configuration.SecurityConfiguration;
import com.ricardo.materialsreturn.identity.adapter.out.security.DatabaseUserDetailsService;
import com.ricardo.materialsreturn.identity.application.port.out.UserRepository;
import com.ricardo.materialsreturn.identity.domain.AppUser;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.junit.jupiter.web.SpringJUnitWebConfig;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import org.springframework.web.servlet.config.annotation.EnableWebMvc;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringJUnitWebConfig(classes = {
        SecurityConfiguration.class,
        AuthController.class,
        AuthSecurityTest.TestConfiguration.class
})
class AuthSecurityTest {

    private static final String PASSWORD = "senha-ficticia-para-teste";

    @Autowired
    private WebApplicationContext context;

    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        mvc = MockMvcBuilders.webAppContextSetup(context)
                .apply(springSecurity())
                .build();
    }

    @Test
    void shouldProvideCsrfWithoutLogin() throws Exception {
        mvc.perform(get("/auth/csrf"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andExpect(jsonPath("$.headerName").value("X-CSRF-TOKEN"));
    }

    @Test
    void shouldRejectAccessWithoutLogin() throws Exception {
        mvc.perform(get("/auth/me"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void shouldLoginAndIdentifyUserUsingSession() throws Exception {
        MockHttpSession session = login();

        mvc.perform(get("/auth/me").session(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("ricardo"));
    }

    @Test
    void shouldRejectWrongPassword() throws Exception {
        mvc.perform(post("/auth/login")
                        .with(csrf())
                        .param("username", "ricardo")
                        .param("password", "senha-incorreta"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void shouldRejectInactiveUser() throws Exception {
        mvc.perform(post("/auth/login")
                        .with(csrf())
                        .param("username", "inativo")
                        .param("password", PASSWORD))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void shouldRejectLoginWithoutCsrf() throws Exception {
        mvc.perform(post("/auth/login")
                        .param("username", "ricardo")
                        .param("password", PASSWORD))
                .andExpect(status().isForbidden());
    }

    @Test
    void shouldLogoutAndInvalidateSession() throws Exception {
        MockHttpSession session = login();

        mvc.perform(post("/auth/logout")
                        .session(session)
                        .with(csrf()))
                .andExpect(status().isNoContent());

        org.junit.jupiter.api.Assertions.assertTrue(session.isInvalid());

        mvc.perform(get("/auth/me"))
                .andExpect(status().isUnauthorized());
    }

    private MockHttpSession login() throws Exception {
        var result = mvc.perform(post("/auth/login")
                        .with(csrf())
                        .param("username", "ricardo")
                        .param("password", PASSWORD))
                .andExpect(status().isNoContent())
                .andReturn();

        var session = (MockHttpSession) result.getRequest().getSession(false);
        assertNotNull(session);
        return session;
    }

    @Configuration
    @EnableWebMvc
    @EnableWebSecurity
    static class TestConfiguration {

        @Bean
        PasswordEncoder passwordEncoder() {
            return new IdentityConfiguration().passwordEncoder();
        }

        @Bean
        UserRepository users(PasswordEncoder encoder) {
            UserRepository users = mock(UserRepository.class);
            String hash = encoder.encode(PASSWORD);

            when(users.findByUsername(anyString())).thenReturn(Optional.empty());

            when(users.findByUsername("ricardo")).thenReturn(Optional.of(
                    new AppUser(UUID.randomUUID(), "Ricardo", "ricardo", hash, true)
            ));

            when(users.findByUsername("inativo")).thenReturn(Optional.of(
                    new AppUser(UUID.randomUUID(), "Inativo", "inativo", hash, false)
            ));

            return users;
        }

        @Bean
        DatabaseUserDetailsService userDetailsService(UserRepository users) {
            return new DatabaseUserDetailsService(users);
        }
    }
}
