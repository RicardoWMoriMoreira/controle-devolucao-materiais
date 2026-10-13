package com.ricardo.materialsreturn.catalog.adapter.in.web;

import com.ricardo.materialsreturn.configuration.SecurityConfiguration;
import com.ricardo.materialsreturn.catalog.application.port.in.*;
import com.ricardo.materialsreturn.catalog.application.port.out.CourseRepository;
import com.ricardo.materialsreturn.catalog.application.port.out.MaterialRepository;
import com.ricardo.materialsreturn.catalog.application.usecase.UpdateCourseCompositionService;
import com.ricardo.materialsreturn.catalog.domain.Course;
import com.ricardo.materialsreturn.catalog.domain.Material;
import com.ricardo.materialsreturn.catalog.domain.MaterialType;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringJUnitWebConfig(classes = {
        SecurityConfiguration.class,
        CourseController.class,
        CourseExceptionHandler.class,
        CourseCompositionWebTest.TestConfiguration.class
})
class CourseCompositionWebTest {

    private static final UUID ID =
            UUID.fromString("a8fce5e3-8df5-4ee0-915d-22aca4c6c613");
    private static final String URL = "/courses/" + ID + "/composition";

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private CourseRepository courses;

    @Autowired
    private MaterialRepository materials;

    private MockMvc mvc;
    private Course original;

    @BeforeEach
    void setUp() {
        reset(courses, materials);
        original = new Course(
                ID, "Curso web", List.of("PR.0354", "SN.0201")
        );
        when(courses.findById(ID)).thenReturn(Optional.of(original));
        when(materials.findByCode("PR.0354")).thenReturn(Optional.of(
                new Material("PR.0354", "Apostila", MaterialType.APOSTILA)
        ));

        mvc = MockMvcBuilders.webAppContextSetup(context)
                .apply(springSecurity())
                .build();
    }

    @Test
    void shouldUpdateCompositionPreservingOriginal() throws Exception {
        when(courses.updateCompositionIfUnchanged(any(), any())).thenReturn(true);

        mvc.perform(put(URL)
                        .with(user("ricardo"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "materialCodes":["PR.0354"],
                                  "expectedMaterialCodes":["PR.0354","SN.0201"]
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(ID.toString()))
                .andExpect(jsonPath("$.name").value("Curso web"))
                .andExpect(jsonPath("$.active").value(true))
                .andExpect(jsonPath("$.materialCodes.length()").value(1))
                .andExpect(jsonPath("$.materialCodes[0]").value("PR.0354"));

        verify(courses).updateCompositionIfUnchanged(same(original), any());
        assertEquals(List.of("PR.0354", "SN.0201"), original.getMaterialCodes());
    }

    @Test
    void shouldAcceptOriginalCompositionInDifferentOrder() throws Exception {
        when(courses.updateCompositionIfUnchanged(any(), any())).thenReturn(true);

        mvc.perform(put(URL)
                        .with(user("ricardo"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "materialCodes":["PR.0354"],
                                  "expectedMaterialCodes":["SN.0201","PR.0354"]
                                }
                                """))
                .andExpect(status().isOk());

        verify(courses).updateCompositionIfUnchanged(same(original), any());
    }

    @Test
    void shouldRejectOutdatedCompositionWithoutUpdating() throws Exception {
        mvc.perform(put(URL)
                        .with(user("ricardo"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "materialCodes":["PR.0354"],
                                  "expectedMaterialCodes":["PR.0354","MA.0037"]
                                }
                                """))
                .andExpect(status().isConflict())
                .andExpect(content().contentTypeCompatibleWith(
                        MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.detail").value(
                        "A composicao mudou. Consulte o curso antes de tentar novamente."));

        verify(courses, never()).updateCompositionIfUnchanged(any(), any());
        verifyNoInteractions(materials);
        assertEquals(List.of("PR.0354", "SN.0201"), original.getMaterialCodes());
    }

    @Test
    void shouldRequireOriginalCompositionBeforeAccessingRepositories()
            throws Exception {
        mvc.perform(put(URL)
                        .with(user("ricardo"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"materialCodes":["PR.0354"]}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field").value(
                        "expectedMaterialCodes"))
                .andExpect(jsonPath("$.errors[0].message").value(
                        "Informe a composicao original do curso."));

        verifyNoInteractions(courses, materials);
    }

    @Test
    void shouldAcceptEmptyOriginalAndNewCompositions() throws Exception {
        Course empty = new Course(ID, "Curso web", List.of());
        when(courses.findById(ID)).thenReturn(Optional.of(empty));
        when(courses.updateCompositionIfUnchanged(any(), any())).thenReturn(true);

        mvc.perform(put(URL)
                        .with(user("ricardo"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"materialCodes":[],"expectedMaterialCodes":[]}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.materialCodes").isEmpty());

        verify(courses).updateCompositionIfUnchanged(same(empty), any());
        verifyNoInteractions(materials);
    }

    @Test
    void shouldRejectCompositionUpdateWithoutCsrf() throws Exception {
        mvc.perform(put(URL)
                        .with(user("ricardo"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "materialCodes":["PR.0354"],
                                  "expectedMaterialCodes":["PR.0354","SN.0201"]
                                }
                                """))
                .andExpect(status().isForbidden());

        verifyNoInteractions(courses, materials);
    }

    @Test
    void shouldRejectCompositionUpdateWithoutAuthentication() throws Exception {
        mvc.perform(put(URL)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "materialCodes":["PR.0354"],
                                  "expectedMaterialCodes":["PR.0354","SN.0201"]
                                }
                                """))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(courses, materials);
    }

    @Test
    void shouldClearExistingCompositionPreservingOriginal() throws Exception {
        when(courses.updateCompositionIfUnchanged(any(), any())).thenReturn(true);

        mvc.perform(put(URL)
                        .with(user("ricardo"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(compositionBody("[]", "[\"PR.0354\",\"SN.0201\"]")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.materialCodes").isEmpty())
                .andExpect(jsonPath("$.active").value(true));

        var captured = org.mockito.ArgumentCaptor.forClass(Course.class);
        verify(courses).updateCompositionIfUnchanged(same(original), captured.capture());
        assertTrue(captured.getValue().getMaterialCodes().isEmpty());
        assertEquals(List.of("PR.0354", "SN.0201"), original.getMaterialCodes());
        verifyNoInteractions(materials);
    }

    @org.junit.jupiter.params.ParameterizedTest(name = "{0}")
    @org.junit.jupiter.params.provider.MethodSource("additionalInvalidCompositionFields")
    void shouldRejectAdditionalInvalidCompositionFields(
            String scenario,
            String body
    ) throws Exception {
        mvc.perform(put(URL)
                        .with(user("ricardo"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.errors").isNotEmpty());

        verifyNoInteractions(courses, materials);
        assertEquals(List.of("PR.0354", "SN.0201"), original.getMaterialCodes());
    }

    static java.util.stream.Stream<
            org.junit.jupiter.params.provider.Arguments
    > additionalInvalidCompositionFields() {
        var cases = new java.util.ArrayList<
                org.junit.jupiter.params.provider.Arguments
        >();

        cases.add(org.junit.jupiter.params.provider.Arguments.of(
                "Nova composicao ausente",
                "{\"expectedMaterialCodes\":[\"PR.0354\",\"SN.0201\"]}"
        ));
        cases.add(org.junit.jupiter.params.provider.Arguments.of(
                "Nova composicao nula",
                compositionBody("null", "[\"PR.0354\",\"SN.0201\"]")
        ));
        cases.add(org.junit.jupiter.params.provider.Arguments.of(
                "Composicao original nula",
                compositionBody("[\"PR.0354\"]", "null")
        ));

        for (String field : List.of("materialCodes", "expectedMaterialCodes")) {
            for (String invalid : List.of(
                    "[null]", "[\"\"]", "[\"   \"]",
                    "[\"" + "A".repeat(101) + "\"]"
            )) {
                String body = field.equals("materialCodes")
                        ? compositionBody(invalid, "[\"PR.0354\",\"SN.0201\"]")
                        : compositionBody("[\"PR.0354\"]", invalid);

                cases.add(org.junit.jupiter.params.provider.Arguments.of(
                        field + " invalido: " + invalid, body
                ));
            }
        }

        return cases.stream();
    }

    @org.junit.jupiter.params.ParameterizedTest
    @org.junit.jupiter.params.provider.ValueSource(
            strings = {"materialCodes", "expectedMaterialCodes"}
    )
    void shouldRejectRepeatedCompositionCodesWithoutUpdating(String field)
            throws Exception {
        String body = field.equals("materialCodes")
                ? compositionBody(
                        "[\"PR.0354\",\"PR.0354\"]",
                        "[\"PR.0354\",\"SN.0201\"]")
                : compositionBody(
                        "[\"PR.0354\"]",
                        "[\"PR.0354\",\"PR.0354\"]");

        mvc.perform(put(URL)
                        .with(user("ricardo"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));

        verify(courses, never()).updateCompositionIfUnchanged(any(), any());
        verifyNoInteractions(materials);
        assertEquals(List.of("PR.0354", "SN.0201"), original.getMaterialCodes());
    }

    @Test
    void shouldReturnNotFoundForMissingCourseWithoutUpdating() throws Exception {
        when(courses.findById(ID)).thenReturn(Optional.empty());

        mvc.perform(put(URL)
                        .with(user("ricardo"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validCompositionBody()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));

        verify(courses, never()).updateCompositionIfUnchanged(any(), any());
        verifyNoInteractions(materials);
    }

    @Test
    void shouldRejectUnregisteredMaterialWithoutUpdating() throws Exception {
        when(materials.findByCode("PR.0354")).thenReturn(Optional.empty());

        mvc.perform(put(URL)
                        .with(user("ricardo"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validCompositionBody()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value(
                        "Material nao cadastrado: PR.0354"));

        verify(materials).findByCode("PR.0354");
        verify(courses, never()).updateCompositionIfUnchanged(any(), any());
        assertEquals(List.of("PR.0354", "SN.0201"), original.getMaterialCodes());
    }

    @Test
    void shouldRejectInactiveMaterialWithoutUpdating() throws Exception {
        Material inactive = mock(Material.class);
        when(inactive.isActive()).thenReturn(false);
        when(materials.findByCode("PR.0354")).thenReturn(Optional.of(inactive));

        mvc.perform(put(URL)
                        .with(user("ricardo"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validCompositionBody()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("Material inativo: PR.0354"));

        verify(courses, never()).updateCompositionIfUnchanged(any(), any());
        assertEquals(List.of("PR.0354", "SN.0201"), original.getMaterialCodes());
    }

    @Test
    void shouldReturnConflictWhenCompositionWriteFails() throws Exception {
        when(courses.updateCompositionIfUnchanged(any(), any())).thenReturn(false);

        mvc.perform(put(URL)
                        .with(user("ricardo"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validCompositionBody()))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.detail").value(
                        "A composicao mudou. Consulte o curso antes de tentar novamente."));

        verify(courses).updateCompositionIfUnchanged(same(original), any());
        assertEquals(List.of("PR.0354", "SN.0201"), original.getMaterialCodes());
    }

    @Test
    void shouldRejectInvalidCourseUuidBeforeAccessingRepositories()
            throws Exception {
        mvc.perform(put("/courses/uuid-invalido/composition")
                        .with(user("ricardo"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validCompositionBody()))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(courses, materials);
    }

    private static String validCompositionBody() {
        return compositionBody(
                "[\"PR.0354\"]", "[\"PR.0354\",\"SN.0201\"]"
        );
    }

    private static String compositionBody(String current, String expected) {
        return "{\"materialCodes\":" + current
                + ",\"expectedMaterialCodes\":" + expected + "}";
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
        UpdateCourseCompositionUseCase updateUseCase(
                CourseRepository courses,
                MaterialRepository materials
        ) {
            return new UpdateCourseCompositionService(courses, materials);
        }

        @Bean
        RegisterCourseUseCase registerUseCase() {
            return mock(RegisterCourseUseCase.class);
        }

        @Bean
        ListCoursesUseCase listUseCase() {
            return mock(ListCoursesUseCase.class);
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
