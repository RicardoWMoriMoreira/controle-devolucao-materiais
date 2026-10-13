package com.ricardo.materialsreturn.events.adapter.in.web;

import com.ricardo.materialsreturn.configuration.SecurityConfiguration;
import com.ricardo.materialsreturn.events.application.port.in.*;
import com.ricardo.materialsreturn.events.application.port.out.CourseCatalog;
import com.ricardo.materialsreturn.events.application.port.out.EventRepository;
import com.ricardo.materialsreturn.events.application.usecase.RegisterEventService;
import com.ricardo.materialsreturn.events.domain.CourseEvent;
import com.ricardo.materialsreturn.events.domain.ReturnStatus;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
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
        com.ricardo.materialsreturn.configuration.JsonConfiguration.class,
        EventController.class,
        EventExceptionHandler.class,
        EventRegistrationWebTest.TestConfiguration.class
})
class EventRegistrationWebTest {

    private static final UUID COURSE_ID =
            UUID.fromString("a8fce5e3-8df5-4ee0-915d-22aca4c6c613");
    private static final String ITEM = """
            {"materialCode":"WEB-001","receivedQuantity":20,"distributedQuantity":15}
            """;
    private static final String VALID_BODY = body("[" + ITEM + "]");

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private EventRepository events;

    @Autowired
    private CourseCatalog catalog;

    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        reset(events, catalog);
        configureCourse(List.of("WEB-001"), List.of(), true);
        mvc = MockMvcBuilders.webAppContextSetup(context)
                .apply(springSecurity())
                .build();
    }

    @ParameterizedTest
    @MethodSource("validQuantities")
    void shouldRegisterAndCalculateStatus(
            int received,
            int distributed,
            ReturnStatus expectedStatus
    ) throws Exception {
        String item = """
                {"materialCode":"WEB-001","receivedQuantity":%d,"distributedQuantity":%d}
                """.formatted(received, distributed);

        mvc.perform(post("/events")
                        .with(user("ricardo"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body("[" + item + "]")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.number").value("WEB-EVENT-001"))
                .andExpect(jsonPath("$.courseId").value(COURSE_ID.toString()))
                .andExpect(jsonPath("$.returnStatus").value(expectedStatus.name()))
                .andExpect(jsonPath("$.items.length()").value(1))
                .andExpect(jsonPath("$.items[0].materialCode").value("WEB-001"))
                .andExpect(jsonPath("$.items[0].receivedQuantity").value(received))
                .andExpect(jsonPath("$.items[0].distributedQuantity").value(distributed))
                .andExpect(jsonPath("$.items[0].returnQuantity").value(received - distributed));

        var captured = ArgumentCaptor.forClass(CourseEvent.class);
        verify(events).save(captured.capture());
        assertEquals("WEB-EVENT-001", captured.getValue().getNumber());
        assertEquals(COURSE_ID, captured.getValue().getCourseId());
        assertEquals(expectedStatus, captured.getValue().getReturnStatus());
        assertEquals(received,
                captured.getValue().getItems().getFirst().getReceivedQuantity());
        assertEquals(distributed,
                captured.getValue().getItems().getFirst().getDistributedQuantity());
    }

    static Stream<Arguments> validQuantities() {
        return Stream.of(
                Arguments.of(20, 15, ReturnStatus.NAO_ENTREGUE),
                Arguments.of(0, 0, ReturnStatus.SEM_MATERIAIS_A_DEVOLVER)
        );
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("invalidFields")
    void shouldRejectInvalidFieldsBeforeAccessingPorts(
            String scenario,
            String requestBody
    ) throws Exception {
        mvc.perform(post("/events")
                        .with(user("ricardo"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.errors").isNotEmpty());

        verifyNoInteractions(events, catalog);
    }

    static Stream<Arguments> invalidFields() {
        String validItems = "[" + ITEM + "]";
        return Stream.of(
                Arguments.of("Numero ausente",
                        VALID_BODY.replace("\"number\":\"WEB-EVENT-001\",", "")),
                Arguments.of("Numero vazio",
                        VALID_BODY.replace("WEB-EVENT-001", "")),
                Arguments.of("Numero somente espacos",
                        VALID_BODY.replace("WEB-EVENT-001", "   ")),
                Arguments.of("Curso ausente",
                        VALID_BODY.replace("\"courseId\":\"" + COURSE_ID + "\",", "")),
                Arguments.of("Curso nulo",
                        VALID_BODY.replace("\"" + COURSE_ID + "\"", "null")),
                Arguments.of("Itens ausentes",
                        "{\"number\":\"WEB-EVENT-001\",\"courseId\":\"" + COURSE_ID + "\"}"),
                Arguments.of("Itens nulos", body("null")),
                Arguments.of("Itens vazios", body("[]")),
                Arguments.of("Item nulo", body("[null]")),
                Arguments.of("Codigo ausente",
                        body(validItems.replace("\"materialCode\":\"WEB-001\",", ""))),
                Arguments.of("Codigo somente espacos",
                        body(validItems.replace("WEB-001", "   "))),
                Arguments.of("Codigo acima de 100 caracteres",
                        body(validItems.replace("WEB-001", "A".repeat(101)))),
                Arguments.of("Recebido ausente",
                        body(validItems.replace("\"receivedQuantity\":20,", ""))),
                Arguments.of("Recebido negativo",
                        body(validItems.replace("\"receivedQuantity\":20", "\"receivedQuantity\":-1"))),
                Arguments.of("Entregue ausente",
                        body(validItems.replace(",\"distributedQuantity\":15", ""))),
                Arguments.of("Entregue negativo",
                        body(validItems.replace("\"distributedQuantity\":15", "\"distributedQuantity\":-1")))
        );
    }

    @Test
    void shouldRejectDistributionAboveReceivedWithoutSaving() throws Exception {
        mvc.perform(post("/events")
                        .with(user("ricardo"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_BODY.replace(
                                "\"distributedQuantity\":15", "\"distributedQuantity\":21")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));

        verifyNoInteractions(events, catalog);
    }

    @Test
    void shouldRejectDuplicateNumberWithoutSaving() throws Exception {
        when(events.existsByNumber("WEB-EVENT-001")).thenReturn(true);

        mvc.perform(post("/events")
                        .with(user("ricardo"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_BODY))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.title").value("Numero de evento duplicado"));

        verify(events).existsByNumber("WEB-EVENT-001");
        verify(events, never()).save(any());
        verifyNoInteractions(catalog);
    }

    @Test
    void shouldRejectRepeatedItemsWithoutSaving() throws Exception {
        mvc.perform(post("/events")
                        .with(user("ricardo"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body("[" + ITEM + "," + ITEM + "]")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));

        verifyNoInteractions(events, catalog);
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("unavailableCourses")
    void shouldRejectUnavailableCourseOrIncompatibleComposition(
            String scenario,
            boolean exists,
            boolean active,
            List<String> codes,
            List<String> unavailable
    ) throws Exception {
        if (exists) {
            configureCourse(codes, unavailable, active);
        } else {
            when(catalog.findById(COURSE_ID)).thenReturn(Optional.empty());
        }

        mvc.perform(post("/events")
                        .with(user("ricardo"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_BODY))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));

        verify(catalog).findById(COURSE_ID);
        verify(events, never()).save(any());
    }

    static Stream<Arguments> unavailableCourses() {
        return Stream.of(
                Arguments.of("Curso inexistente", false, true,
                        List.of("WEB-001"), List.of()),
                Arguments.of("Curso inativo", true, false,
                        List.of("WEB-001"), List.of()),
                Arguments.of("Material indisponivel", true, true,
                        List.of("WEB-001"), List.of("WEB-001")),
                Arguments.of("Material previsto ausente no evento", true, true,
                        List.of("WEB-001", "WEB-002"), List.of()),
                Arguments.of("Material do evento fora da composicao", true, true,
                        List.of("WEB-002"), List.of())
        );
    }

    @Test
    void shouldRejectRegistrationWithoutCsrf() throws Exception {
        mvc.perform(post("/events")
                        .with(user("ricardo"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_BODY))
                .andExpect(status().isForbidden());

        verifyNoInteractions(events, catalog);
    }

    @Test
    void shouldRejectRegistrationWithoutAuthentication() throws Exception {
        mvc.perform(post("/events")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_BODY))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(events, catalog);
    }

    private static String body(String items) {
        return "{\"number\":\"WEB-EVENT-001\",\"courseId\":\""
                + COURSE_ID + "\",\"items\":" + items + "}";
    }

    private void configureCourse(
            List<String> codes,
            List<String> unavailable,
            boolean active
    ) {
        when(catalog.findById(COURSE_ID)).thenReturn(Optional.of(
                new CourseCatalog.CourseComposition(
                        COURSE_ID, codes, unavailable, active
                )
        ));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("invalidJsonConversions")
    void shouldRejectInvalidJsonConversion(
            String scenario,
            String requestBody
    ) throws Exception {
        mvc.perform(post("/events")
                        .with(user("ricardo"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(events, catalog);
    }

    static Stream<Arguments> invalidJsonConversions() {
        return Stream.of(
                Arguments.of("Recebido fracionario",
                        VALID_BODY.replace(
                                "\"receivedQuantity\":20",
                                "\"receivedQuantity\":20.5")),
                Arguments.of("Entregue fracionario",
                        VALID_BODY.replace(
                                "\"distributedQuantity\":15",
                                "\"distributedQuantity\":15.5")),
                Arguments.of("Recebido acima de Integer",
                        VALID_BODY.replace(
                                "\"receivedQuantity\":20",
                                "\"receivedQuantity\":2147483648")),
                Arguments.of("Entregue acima de Integer",
                        VALID_BODY.replace(
                                "\"distributedQuantity\":15",
                                "\"distributedQuantity\":2147483648")),
                Arguments.of("UUID de curso invalido",
                        VALID_BODY.replace(
                                COURSE_ID.toString(), "uuid-invalido"))
        );
    }

    @Configuration
    @EnableWebMvc
    @EnableWebSecurity
    static class TestConfiguration {

        @Bean
        EventRepository events() {
            return mock(EventRepository.class);
        }

        @Bean
        CourseCatalog catalog() {
            return mock(CourseCatalog.class);
        }

        @Bean
        RegisterEventUseCase registerUseCase(
                EventRepository events,
                CourseCatalog catalog
        ) {
            return new RegisterEventService(events, catalog);
        }

        @Bean
        FindEventUseCase findUseCase() {
            return mock(FindEventUseCase.class);
        }

        @Bean
        ListEventsUseCase listUseCase() {
            return mock(ListEventsUseCase.class);
        }

        @Bean
        ConfirmEventReturnUseCase confirmUseCase() {
            return mock(ConfirmEventReturnUseCase.class);
        }

        @Bean
        ReopenEventReturnUseCase reopenUseCase() {
            return mock(ReopenEventReturnUseCase.class);
        }

        @Bean
        CorrectEventQuantitiesUseCase correctUseCase() {
            return mock(CorrectEventQuantitiesUseCase.class);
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
