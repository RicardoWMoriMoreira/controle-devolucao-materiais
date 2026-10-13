package com.ricardo.materialsreturn.catalog.adapter.in.web;

import com.ricardo.materialsreturn.configuration.SecurityConfiguration;
import com.ricardo.materialsreturn.catalog.application.port.in.*;
import com.ricardo.materialsreturn.catalog.application.port.out.MaterialRepository;
import com.ricardo.materialsreturn.catalog.application.usecase.RegisterMaterialService;
import com.ricardo.materialsreturn.catalog.domain.Material;
import com.ricardo.materialsreturn.catalog.domain.MaterialType;
import java.util.stream.Stream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.MediaType;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;
import org.springframework.test.context.junit.jupiter.web.SpringJUnitWebConfig;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import org.springframework.web.servlet.config.annotation.EnableWebMvc;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringJUnitWebConfig(classes = {
        SecurityConfiguration.class,
        MaterialController.class,
        MaterialExceptionHandler.class,
        MaterialRegistrationWebTest.TestConfiguration.class
})
class MaterialRegistrationWebTest {

    private static final String VALID_BODY = """
            {"code":"WEB-001","description":"Apostila web","type":"APOSTILA"}
            """;

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private MaterialRepository materials;

    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        reset(materials);
        mvc = MockMvcBuilders.webAppContextSetup(context)
                .apply(springSecurity())
                .build();
    }

    @ParameterizedTest
    @EnumSource(value = MaterialType.class, names = {"APOSTILA", "KIT_ESTOJO"})
    void shouldRegisterValidMaterial(MaterialType type) throws Exception {
        String body = """
                {"code":"WEB-001","description":"Material web","type":"%s"}
                """.formatted(type.name());

        mvc.perform(post("/materials")
                        .with(user("ricardo"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.code").value("WEB-001"))
                .andExpect(jsonPath("$.description").value("Material web"))
                .andExpect(jsonPath("$.type").value(type.name()))
                .andExpect(jsonPath("$.active").value(true));

        var captured = ArgumentCaptor.forClass(Material.class);
        verify(materials).existsByCode("WEB-001");
        verify(materials).save(captured.capture());

        assertEquals("WEB-001", captured.getValue().getCode());
        assertEquals("Material web", captured.getValue().getDescription());
        assertEquals(type, captured.getValue().getType());
        assertTrue(captured.getValue().isActive());
    }

    @Test
    void shouldRejectDuplicateWithoutSaving() throws Exception {
        when(materials.existsByCode("WEB-001")).thenReturn(true);

        mvc.perform(post("/materials")
                        .with(user("ricardo"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_BODY))
                .andExpect(status().isConflict())
                .andExpect(content().contentTypeCompatibleWith(
                        MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.title").value(
                        "Codigo de material duplicado"));

        verify(materials).existsByCode("WEB-001");
        verify(materials, never()).save(any());
        verifyNoMoreInteractions(materials);
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("invalidFields")
    void shouldRejectInvalidFieldsBeforeAccessingRepository(
            String scenario,
            String body,
            String field
    ) throws Exception {
        mvc.perform(post("/materials")
                        .with(user("ricardo"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(
                        MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.errors[0].field").value(field));

        verifyNoInteractions(materials);
    }

    static Stream<Arguments> invalidFields() {
        return Stream.of(
                Arguments.of("Codigo ausente", """
                        {"description":"Apostila","type":"APOSTILA"}
                        """, "code"),
                Arguments.of("Codigo vazio", """
                        {"code":"","description":"Apostila","type":"APOSTILA"}
                        """, "code"),
                Arguments.of("Codigo somente espacos", """
                        {"code":"   ","description":"Apostila","type":"APOSTILA"}
                        """, "code"),
                Arguments.of("Codigo acima de 100 caracteres", """
                        {"code":"%s","description":"Apostila","type":"APOSTILA"}
                        """.formatted("A".repeat(101)), "code"),
                Arguments.of("Descricao ausente", """
                        {"code":"WEB-001","type":"APOSTILA"}
                        """, "description"),
                Arguments.of("Descricao vazia", """
                        {"code":"WEB-001","description":"","type":"APOSTILA"}
                        """, "description"),
                Arguments.of("Descricao somente espacos", """
                        {"code":"WEB-001","description":"   ","type":"APOSTILA"}
                        """, "description"),
                Arguments.of("Tipo ausente", """
                        {"code":"WEB-001","description":"Apostila"}
                        """, "type"),
                Arguments.of("Tipo nulo", """
                        {"code":"WEB-001","description":"Apostila","type":null}
                        """, "type")
        );
    }

    @Test
    void shouldRejectUnknownTypeBeforeAccessingRepository() throws Exception {
        mvc.perform(post("/materials")
                        .with(user("ricardo"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "code":"WEB-001",
                                  "description":"Apostila",
                                  "type":"TIPO_INEXISTENTE"
                                }
                                """))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(materials);
    }

    @Test
    void shouldRejectRegistrationWithoutCsrf() throws Exception {
        mvc.perform(post("/materials")
                        .with(user("ricardo"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_BODY))
                .andExpect(status().isForbidden());

        verifyNoInteractions(materials);
    }

    @Test
    void shouldRejectRegistrationWithoutAuthentication() throws Exception {
        mvc.perform(post("/materials")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_BODY))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(materials);
    }

    @Configuration
    @EnableWebMvc
    @EnableWebSecurity
    static class TestConfiguration {

        @Bean
        MaterialRepository materials() {
            return mock(MaterialRepository.class);
        }

        @Bean
        RegisterMaterialUseCase registerUseCase(MaterialRepository materials) {
            return new RegisterMaterialService(materials);
        }

        @Bean
        ListMaterialsUseCase listUseCase() {
            return mock(ListMaterialsUseCase.class);
        }

        @Bean
        DeactivateMaterialUseCase deactivateUseCase() {
            return mock(DeactivateMaterialUseCase.class);
        }

        @Bean
        ReactivateMaterialUseCase reactivateUseCase() {
            return mock(ReactivateMaterialUseCase.class);
        }

        @Bean
        UserDetailsService userDetailsService() {
            return new InMemoryUserDetailsManager(
                    User.withUsername("ricardo")
                            .password("{noop}senha-ficticia-de-teste")
                            .roles("USER")
                            .build()
            );
        }
    }
}
