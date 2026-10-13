package com.ricardo.materialsreturn.events.adapter.in.web;

import com.ricardo.materialsreturn.configuration.SecurityConfiguration;
import com.ricardo.materialsreturn.events.application.port.in.*;
import com.ricardo.materialsreturn.events.application.port.out.EventRepository;
import com.ricardo.materialsreturn.events.application.usecase.ConfirmEventReturnService;
import com.ricardo.materialsreturn.events.application.usecase.ReopenEventReturnService;
import com.ricardo.materialsreturn.events.domain.CourseEvent;
import com.ricardo.materialsreturn.events.domain.EventItem;
import com.ricardo.materialsreturn.events.domain.ReturnStatus;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Stream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;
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
        EventController.class,
        EventExceptionHandler.class,
        EventReturnWebTest.TestConfiguration.class
})
class EventReturnWebTest {

    private static final String NUMBER = "WEB-RETURN-001";
    private static final UUID COURSE_ID =
            UUID.fromString("a8fce5e3-8df5-4ee0-915d-22aca4c6c613");

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private EventRepository events;

    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        reset(events);
        mvc = MockMvcBuilders.webAppContextSetup(context)
                .apply(springSecurity())
                .build();
    }

    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    void shouldChangeStatusPreservingQuantities(boolean reopen) throws Exception {
        CourseEvent original = event(
                reopen ? ReturnStatus.ENTREGUE : ReturnStatus.NAO_ENTREGUE
        );
        when(events.findByNumber(NUMBER)).thenReturn(Optional.of(original));
        configureUpdate(reopen, true);

        mvc.perform(post(url(reopen))
                        .with(user("ricardo"))
                        .with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.number").value(NUMBER))
                .andExpect(jsonPath("$.courseId").value(COURSE_ID.toString()))
                .andExpect(jsonPath("$.returnStatus").value(
                        reopen ? "NAO_ENTREGUE" : "ENTREGUE"))
                .andExpect(jsonPath("$.items.length()").value(1))
                .andExpect(jsonPath("$.items[0].materialCode").value("WEB-001"))
                .andExpect(jsonPath("$.items[0].receivedQuantity").value(20))
                .andExpect(jsonPath("$.items[0].distributedQuantity").value(15))
                .andExpect(jsonPath("$.items[0].returnQuantity").value(5));

        verifyUpdate(reopen);
        assertEquals(20, original.getItems().getFirst().getReceivedQuantity());
        assertEquals(15, original.getItems().getFirst().getDistributedQuantity());
        assertEquals(5, original.getItems().getFirst().getReturnQuantity());
    }

    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    void shouldReturnNotFoundWithoutUpdating(boolean reopen) throws Exception {
        when(events.findByNumber(NUMBER)).thenReturn(Optional.empty());

        mvc.perform(post(url(reopen))
                        .with(user("ricardo"))
                        .with(csrf()))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(
                        MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(404));

        verify(events).findByNumber(NUMBER);
        verifyNoUpdates();
    }

    @ParameterizedTest
    @MethodSource("incompatibleStates")
    void shouldRejectIncompatibleStateWithoutUpdating(
            boolean reopen,
            ReturnStatus savedStatus
    ) throws Exception {
        CourseEvent original = event(savedStatus);
        when(events.findByNumber(NUMBER)).thenReturn(Optional.of(original));

        mvc.perform(post(url(reopen))
                        .with(user("ricardo"))
                        .with(csrf()))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409));

        verifyNoUpdates();
        assertEquals(savedStatus, original.getReturnStatus());
    }

    static Stream<Arguments> incompatibleStates() {
        return Stream.of(
                Arguments.of(false, ReturnStatus.ENTREGUE),
                Arguments.of(false, ReturnStatus.SEM_MATERIAIS_A_DEVOLVER),
                Arguments.of(true, ReturnStatus.NAO_ENTREGUE),
                Arguments.of(true, ReturnStatus.SEM_MATERIAIS_A_DEVOLVER)
        );
    }

    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    void shouldReturnConflictWhenConditionalUpdateFails(boolean reopen)
            throws Exception {
        when(events.findByNumber(NUMBER)).thenReturn(Optional.of(event(
                reopen ? ReturnStatus.ENTREGUE : ReturnStatus.NAO_ENTREGUE
        )));
        configureUpdate(reopen, false);

        mvc.perform(post(url(reopen))
                        .with(user("ricardo"))
                        .with(csrf()))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.detail").value(
                        "O evento mudou. Consulte seus dados antes de tentar novamente."));

        verifyUpdate(reopen);
    }

    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    void shouldRejectWithoutCsrfBeforeAccessingRepository(boolean reopen)
            throws Exception {
        mvc.perform(post(url(reopen)).with(user("ricardo")))
                .andExpect(status().isForbidden());

        verifyNoInteractions(events);
    }

    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    void shouldRejectWithoutAuthenticationBeforeAccessingRepository(
            boolean reopen
    ) throws Exception {
        mvc.perform(post(url(reopen)).with(csrf()))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(events);
    }

    private CourseEvent event(ReturnStatus savedStatus) {
        int distributed = savedStatus == ReturnStatus.SEM_MATERIAIS_A_DEVOLVER
                ? 20 : 15;
        return CourseEvent.restore(
                NUMBER,
                COURSE_ID,
                List.of(new EventItem("WEB-001", 20, distributed)),
                savedStatus
        );
    }

    private static String url(boolean reopen) {
        return "/events/" + NUMBER + "/return" + (reopen ? "/reopen" : "");
    }

    private void configureUpdate(boolean reopen, boolean accepted) {
        if (reopen) {
            when(events.reopenReturnIfDelivered(NUMBER)).thenReturn(accepted);
        } else {
            when(events.confirmReturnIfPending(NUMBER)).thenReturn(accepted);
        }
    }

    private void verifyUpdate(boolean reopen) {
        if (reopen) {
            verify(events).reopenReturnIfDelivered(NUMBER);
            verify(events, never()).confirmReturnIfPending(anyString());
        } else {
            verify(events).confirmReturnIfPending(NUMBER);
            verify(events, never()).reopenReturnIfDelivered(anyString());
        }
        verify(events, never()).save(any());
    }

    private void verifyNoUpdates() {
        verify(events, never()).confirmReturnIfPending(anyString());
        verify(events, never()).reopenReturnIfDelivered(anyString());
        verify(events, never()).save(any());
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
        ConfirmEventReturnUseCase confirmUseCase(EventRepository events) {
            return new ConfirmEventReturnService(events);
        }

        @Bean
        ReopenEventReturnUseCase reopenUseCase(EventRepository events) {
            return new ReopenEventReturnService(events);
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
