package com.ricardo.materialsreturn.catalog.adapter.in.web;

import com.ricardo.materialsreturn.configuration.SecurityConfiguration;
import com.ricardo.materialsreturn.catalog.application.port.in.*;
import com.ricardo.materialsreturn.catalog.application.port.out.CourseRepository;
import com.ricardo.materialsreturn.catalog.application.port.out.MaterialRepository;
import com.ricardo.materialsreturn.catalog.application.usecase.RegisterCourseService;
import com.ricardo.materialsreturn.catalog.domain.Course;
import com.ricardo.materialsreturn.catalog.domain.Material;
import com.ricardo.materialsreturn.catalog.domain.MaterialType;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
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
        CourseController.class,
        CourseExceptionHandler.class,
        CourseRegistrationWebTest.TestConfiguration.class
})
class CourseRegistrationWebTest {

    private static final String VALID_BODY = """
            {"name":"Curso web","materialCodes":["WEB-001"]}
            """;

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private CourseRepository courses;

    @Autowired
    private MaterialRepository materials;

    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        reset(courses, materials);
        mvc = MockMvcBuilders.webAppContextSetup(context)
                .apply(springSecurity())
                .build();
    }

    @Test
    void shouldRegisterCourseWithActiveMaterial() throws Exception {
        when(materials.findByCode("WEB-001")).thenReturn(Optional.of(
                new Material("WEB-001", "Apostila web", MaterialType.APOSTILA)
        ));

        var result = mvc.perform(post("/courses")
                        .with(user("ricardo"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_BODY))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value("Curso web"))
                .andExpect(jsonPath("$.active").value(true))
                .andExpect(jsonPath("$.materialCodes.length()").value(1))
                .andExpect(jsonPath("$.materialCodes[0]").value("WEB-001"))
                .andReturn();

        var captured = ArgumentCaptor.forClass(Course.class);
        verify(courses).save(captured.capture());
        verify(materials).findByCode("WEB-001");

        Course saved = captured.getValue();
        assertNotNull(saved.getId());
        assertEquals("Curso web", saved.getName());
        assertEquals(List.of("WEB-001"), saved.getMaterialCodes());
        assertTrue(saved.isActive());

        assertEquals(
                saved.getId().toString(),
                com.jayway.jsonpath.JsonPath.read(
                        result.getResponse().getContentAsString(), "$.id"
                )
        );
    }

    @Test
    void shouldRegisterCourseWithEmptyComposition() throws Exception {
        mvc.perform(post("/courses")
                        .with(user("ricardo"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"Curso sem materiais","materialCodes":[]}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.active").value(true))
                .andExpect(jsonPath("$.materialCodes").isEmpty());

        var captured = ArgumentCaptor.forClass(Course.class);
        verify(courses).save(captured.capture());
        assertEquals("Curso sem materiais", captured.getValue().getName());
        assertTrue(captured.getValue().getMaterialCodes().isEmpty());
        verifyNoInteractions(materials);
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("invalidFields")
    void shouldRejectInvalidFieldsBeforeAccessingRepositories(
            String scenario,
            String body
    ) throws Exception {
        mvc.perform(post("/courses")
                        .with(user("ricardo"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(
                        MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.errors").isNotEmpty());

        verifyNoInteractions(courses, materials);
    }

    static Stream<Arguments> invalidFields() {
        return Stream.of(
                Arguments.of("Nome ausente", """
                        {"materialCodes":[]}
                        """),
                Arguments.of("Nome nulo", """
                        {"name":null,"materialCodes":[]}
                        """),
                Arguments.of("Nome vazio", """
                        {"name":"","materialCodes":[]}
                        """),
                Arguments.of("Nome somente espacos", """
                        {"name":"   ","materialCodes":[]}
                        """),
                Arguments.of("Composicao ausente", """
                        {"name":"Curso web"}
                        """),
                Arguments.of("Composicao nula", """
                        {"name":"Curso web","materialCodes":null}
                        """),
                Arguments.of("Codigo nulo", """
                        {"name":"Curso web","materialCodes":[null]}
                        """),
                Arguments.of("Codigo vazio", """
                        {"name":"Curso web","materialCodes":[""]}
                        """),
                Arguments.of("Codigo somente espacos", """
                        {"name":"Curso web","materialCodes":["   "]}
                        """),
                Arguments.of("Codigo acima de 100 caracteres", """
                        {"name":"Curso web","materialCodes":["%s"]}
                        """.formatted("A".repeat(101)))
        );
    }

    @Test
    void shouldRejectRepeatedMaterialCodesWithoutSaving() throws Exception {
        mvc.perform(post("/courses")
                        .with(user("ricardo"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name":"Curso web",
                                  "materialCodes":["WEB-001","WEB-001"]
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));

        verifyNoInteractions(courses, materials);
    }

    @Test
    void shouldRejectUnregisteredMaterialWithoutSaving() throws Exception {
        when(materials.findByCode("WEB-001")).thenReturn(Optional.empty());

        mvc.perform(post("/courses")
                        .with(user("ricardo"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_BODY))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value(
                        "Material nao cadastrado: WEB-001"));

        verify(materials).findByCode("WEB-001");
        verifyNoInteractions(courses);
    }

    @Test
    void shouldRejectInactiveMaterialWithoutSaving() throws Exception {
        Material inactive = mock(Material.class);
        when(inactive.isActive()).thenReturn(false);
        when(materials.findByCode("WEB-001")).thenReturn(Optional.of(inactive));

        mvc.perform(post("/courses")
                        .with(user("ricardo"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_BODY))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("Material inativo: WEB-001"));

        verify(materials).findByCode("WEB-001");
        verifyNoInteractions(courses);
    }

    @Test
    void shouldRejectRegistrationWithoutCsrf() throws Exception {
        mvc.perform(post("/courses")
                        .with(user("ricardo"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_BODY))
                .andExpect(status().isForbidden());

        verifyNoInteractions(courses, materials);
    }

    @Test
    void shouldRejectRegistrationWithoutAuthentication() throws Exception {
        mvc.perform(post("/courses")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_BODY))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(courses, materials);
    }

    @Configuration
    @EnableWebMvc
    @EnableWebSecurity
    static class TestConfiguration {

        @Bean
        CourseRepository courses() {
            return mock(CourseRepository.class);
        }

        @Bean
        MaterialRepository materials() {
            return mock(MaterialRepository.class);
        }

        @Bean
        RegisterCourseUseCase registerUseCase(
                CourseRepository courses,
                MaterialRepository materials
        ) {
            return new RegisterCourseService(courses, materials);
        }

        @Bean
        ListCoursesUseCase listUseCase() {
            return mock(ListCoursesUseCase.class);
        }

        @Bean
        UpdateCourseCompositionUseCase updateUseCase() {
            return mock(UpdateCourseCompositionUseCase.class);
        }

        @Bean
        DeactivateCourseUseCase deactivateUseCase() {
            return mock(DeactivateCourseUseCase.class);
        }

        @Bean
        ReactivateCourseUseCase reactivateUseCase() {
            return mock(ReactivateCourseUseCase.class);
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
