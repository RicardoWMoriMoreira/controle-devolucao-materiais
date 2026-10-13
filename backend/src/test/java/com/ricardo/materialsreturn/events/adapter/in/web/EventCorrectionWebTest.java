package com.ricardo.materialsreturn.events.adapter.in.web;

import com.ricardo.materialsreturn.configuration.SecurityConfiguration;
import com.ricardo.materialsreturn.events.application.port.in.*;
import com.ricardo.materialsreturn.events.application.port.out.EventRepository;
import com.ricardo.materialsreturn.events.application.usecase.CorrectEventQuantitiesService;
import com.ricardo.materialsreturn.events.domain.CourseEvent;
import com.ricardo.materialsreturn.events.domain.EventItem;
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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringJUnitWebConfig(classes = {
        SecurityConfiguration.class,
        com.ricardo.materialsreturn.configuration.JsonConfiguration.class,
        EventController.class,
        EventExceptionHandler.class,
        EventCorrectionWebTest.TestConfiguration.class
})
class EventCorrectionWebTest {

    private static final String URL =
            "/events/WEB-001/items/PR.0354/quantities";

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private EventRepository repository;

    private MockMvc mvc;
    private CourseEvent original;

    @BeforeEach
    void setUp() {
        reset(repository);
        original = new CourseEvent(
                "WEB-001", UUID.randomUUID(),
                List.of(new EventItem("PR.0354", 20, 11))
        );
        when(repository.findByNumber("WEB-001"))
                .thenReturn(Optional.of(original));

        mvc = MockMvcBuilders.webAppContextSetup(context)
                .apply(springSecurity())
                .build();
    }

    @Test
    void shouldReturnUpdatedQuantitiesWithoutChangingOriginal() throws Exception {
        when(repository.correctIfUnchanged(any(), any())).thenReturn(true);

        mvc.perform(patch(URL)
                        .with(user("ricardo"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"receivedQuantity":20,"distributedQuantity":15,"expectedReceivedQuantity":20,"expectedDistributedQuantity":11}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.number").value("WEB-001"))
                .andExpect(jsonPath("$.returnStatus").value("NAO_ENTREGUE"))
                .andExpect(jsonPath("$.items[0].materialCode").value("PR.0354"))
                .andExpect(jsonPath("$.items[0].receivedQuantity").value(20))
                .andExpect(jsonPath("$.items[0].distributedQuantity").value(15))
                .andExpect(jsonPath("$.items[0].returnQuantity").value(5));

        verify(repository).correctIfUnchanged(same(original), any());
        assertEquals(11, original.getItems().getFirst().getDistributedQuantity());
        assertEquals(9, original.getItems().getFirst().getReturnQuantity());
    }

    @Test
    void shouldRejectDistributionAboveReceivedWithoutUpdating() throws Exception {
        mvc.perform(patch(URL)
                        .with(user("ricardo"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"receivedQuantity":20,"distributedQuantity":21,"expectedReceivedQuantity":20,"expectedDistributedQuantity":11}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(
                        MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.title").value("Dados do evento invalidos"));

        verify(repository, never()).correctIfUnchanged(any(), any());
        assertEquals(11, original.getItems().getFirst().getDistributedQuantity());
    }

    @Test
    void shouldRejectNegativeQuantityBeforeAccessingRepository() throws Exception {
        mvc.perform(patch(URL)
                        .with(user("ricardo"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"receivedQuantity":-1,"distributedQuantity":0,"expectedReceivedQuantity":20,"expectedDistributedQuantity":11}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field").value("receivedQuantity"))
                .andExpect(jsonPath("$.errors[0].message").value(
                        "A quantidade recebida nao pode ser negativa."));

        verifyNoInteractions(repository);
    }

    @Test
    void shouldRejectMissingQuantityBeforeAccessingRepository() throws Exception {
        mvc.perform(patch(URL)
                        .with(user("ricardo"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"receivedQuantity":20,"expectedReceivedQuantity":20,"expectedDistributedQuantity":11}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field").value("distributedQuantity"))
                .andExpect(jsonPath("$.errors[0].message").value(
                        "Informe a quantidade entregue aos alunos."));

        verifyNoInteractions(repository);
    }

    @Test
    void shouldReturnConflictWhenConditionalCorrectionFails() throws Exception {
        when(repository.correctIfUnchanged(any(), any())).thenReturn(false);

        mvc.perform(patch(URL)
                        .with(user("ricardo"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"receivedQuantity":20,"distributedQuantity":15,"expectedReceivedQuantity":20,"expectedDistributedQuantity":11}
                                """))
                .andExpect(status().isConflict())
                .andExpect(content().contentTypeCompatibleWith(
                        MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.detail").value(
                        "O evento mudou. Consulte seus dados antes de tentar novamente."));

        verify(repository).correctIfUnchanged(same(original), any());
        assertEquals(11, original.getItems().getFirst().getDistributedQuantity());
    }

    @Test
    void shouldRejectCorrectionWithoutCsrf() throws Exception {
        mvc.perform(patch(URL)
                        .with(user("ricardo"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"receivedQuantity":20,"distributedQuantity":15,"expectedReceivedQuantity":20,"expectedDistributedQuantity":11}
                                """))
                .andExpect(status().isForbidden());

        verifyNoInteractions(repository);
    }

    @Test
    void shouldRejectCorrectionWithoutAuthentication() throws Exception {
        mvc.perform(patch(URL)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"receivedQuantity":20,"distributedQuantity":15,"expectedReceivedQuantity":20,"expectedDistributedQuantity":11}
                                """))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(repository);
    }

    @org.junit.jupiter.params.ParameterizedTest(name = "{0}: {1}")
    @org.junit.jupiter.params.provider.MethodSource("invalidJsonConversions")
    void shouldRejectInvalidJsonConversion(
            String field,
            String value,
            String requestBody
    ) throws Exception {
        mvc.perform(patch(URL)
                        .with(user("ricardo"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(repository);
        assertEquals(20, original.getItems().getFirst().getReceivedQuantity());
        assertEquals(11, original.getItems().getFirst().getDistributedQuantity());
    }

    static java.util.stream.Stream<
            org.junit.jupiter.params.provider.Arguments
    > invalidJsonConversions() {
        String validBody = """
                {"receivedQuantity":20,"distributedQuantity":15,"expectedReceivedQuantity":20,"expectedDistributedQuantity":11}
                """;

        var fields = java.util.Map.of(
                "receivedQuantity", "20",
                "distributedQuantity", "15",
                "expectedReceivedQuantity", "20",
                "expectedDistributedQuantity", "11"
        );

        return fields.entrySet().stream().flatMap(entry ->
                java.util.stream.Stream.of("20.5", "2147483648")
                        .map(value ->
                                org.junit.jupiter.params.provider.Arguments.of(
                                        entry.getKey(),
                                        value,
                                        validBody.replace(
                                                "\"" + entry.getKey() + "\":" + entry.getValue(),
                                                "\"" + entry.getKey() + "\":" + value
                                        )
                                )
                        )
        );
    }

    @Test
    void shouldReturnNotFoundForMissingEventWithoutCorrecting() throws Exception {
        when(repository.findByNumber("WEB-001")).thenReturn(Optional.empty());

        mvc.perform(patch(URL)
                        .with(user("ricardo"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validCorrectionBody()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));

        verify(repository).findByNumber("WEB-001");
        verify(repository, never()).correctIfUnchanged(any(), any());
    }

    @Test
    void shouldRejectMaterialOutsideEventWithoutCorrecting() throws Exception {
        mvc.perform(patch("/events/WEB-001/items/OUTSIDE-001/quantities")
                        .with(user("ricardo"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validCorrectionBody()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.detail").value(
                        "Material nao pertence ao evento."));

        verify(repository, never()).correctIfUnchanged(any(), any());
        assertOriginalQuantitiesPreserved();
    }

    @org.junit.jupiter.params.ParameterizedTest(name = "{0}: {1}")
    @org.junit.jupiter.params.provider.MethodSource("additionalInvalidOriginalQuantities")
    void shouldRejectAdditionalInvalidOriginalQuantities(
            String field,
            String scenario,
            String body
    ) throws Exception {
        mvc.perform(patch(URL)
                        .with(user("ricardo"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.errors[0].field").value(field));

        verifyNoInteractions(repository);
        assertOriginalQuantitiesPreserved();
    }

    static java.util.stream.Stream<
            org.junit.jupiter.params.provider.Arguments
    > additionalInvalidOriginalQuantities() {
        var fields = java.util.Map.of(
                "expectedReceivedQuantity", "20",
                "expectedDistributedQuantity", "11"
        );

        return fields.entrySet().stream().flatMap(entry -> {
            String token = "\"" + entry.getKey() + "\":" + entry.getValue();
            String body = validCorrectionBody();

            return java.util.stream.Stream.of(
                    org.junit.jupiter.params.provider.Arguments.of(
                            entry.getKey(),
                            "ausente",
                            body.replace("," + token, "")
                    ),
                    org.junit.jupiter.params.provider.Arguments.of(
                            entry.getKey(),
                            "nulo",
                            body.replace(token, "\"" + entry.getKey() + "\":null")
                    ),
                    org.junit.jupiter.params.provider.Arguments.of(
                            entry.getKey(),
                            "negativo",
                            body.replace(token, "\"" + entry.getKey() + "\":-1")
                    )
            );
        });
    }

    @Test
    void shouldRejectOriginalDistributionAboveOriginalReceived()
            throws Exception {
        mvc.perform(patch(URL)
                        .with(user("ricardo"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validCorrectionBody().replace(
                                "\"expectedDistributedQuantity\":11",
                                "\"expectedDistributedQuantity\":21")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));

        verifyNoInteractions(repository);
        assertOriginalQuantitiesPreserved();
    }

    private static String validCorrectionBody() {
        return """
                {"receivedQuantity":20,"distributedQuantity":15,"expectedReceivedQuantity":20,"expectedDistributedQuantity":11}
                """;
    }

    private void assertOriginalQuantitiesPreserved() {
        assertEquals(
                com.ricardo.materialsreturn.events.domain.ReturnStatus.NAO_ENTREGUE,
                original.getReturnStatus()
        );
        assertEquals(1, original.getItems().size());
        assertEquals("PR.0354", original.getItems().getFirst().getMaterialCode());
        assertEquals(20, original.getItems().getFirst().getReceivedQuantity());
        assertEquals(11, original.getItems().getFirst().getDistributedQuantity());
        assertEquals(9, original.getItems().getFirst().getReturnQuantity());
    }

    @Configuration
    @EnableWebMvc
    @EnableWebSecurity
    static class TestConfiguration {

        @Bean
        EventRepository eventRepository() {
            return mock(EventRepository.class);
        }

        @Bean
        CorrectEventQuantitiesUseCase correctUseCase(EventRepository repository) {
            return new CorrectEventQuantitiesService(repository);
        }

        @Bean
        RegisterEventUseCase registerUseCase() {
            return mock(RegisterEventUseCase.class);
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
        UserDetailsService userDetailsService() {
            return new InMemoryUserDetailsManager(
                    User.withUsername("ricardo")
                            .password("{noop}senha-ficticia-de-teste")
                            .roles("USER")
                            .build()
            );
        }
    }

    @Test
    void shouldReturnConflictForOutdatedBrowserQuantities() throws Exception {
        mvc.perform(patch(URL)
                        .with(user("ricardo"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "receivedQuantity":20,
                                  "distributedQuantity":15,
                                  "expectedReceivedQuantity":20,
                                  "expectedDistributedQuantity":10
                                }
                                """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.detail").value(
                        "As quantidades mudaram. Consulte o evento antes de tentar novamente."));

        verify(repository, never()).correctIfUnchanged(any(), any());
        assertEquals(11, original.getItems().getFirst().getDistributedQuantity());
    }

    @Test
    void shouldRequireOriginalQuantitiesBeforeAccessingRepository() throws Exception {
        mvc.perform(patch(URL)
                        .with(user("ricardo"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"receivedQuantity":20,"distributedQuantity":15}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[*].field").value(
                        org.hamcrest.Matchers.hasItems(
                                "expectedReceivedQuantity",
                                "expectedDistributedQuantity"
                        )));

        verifyNoInteractions(repository);
    }
}
