package com.ricardo.materialsreturn.assistant.adapter.in.web;

import com.ricardo.materialsreturn.assistant.application.port.in.QueryPendingReturnsUseCase;
import com.ricardo.materialsreturn.assistant.application.usecase.QueryPendingReturnsService;
import com.ricardo.materialsreturn.configuration.SecurityConfiguration;
import java.time.Clock;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.test.context.junit.jupiter.web.SpringJUnitWebConfig;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import org.springframework.web.servlet.config.annotation.EnableWebMvc;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringJUnitWebConfig(classes = {
        SecurityConfiguration.class,
        PendingReturnsController.class,
        PendingReturnsWebTest.TestConfiguration.class
})
class PendingReturnsWebTest {

    @Autowired
    private WebApplicationContext context;

    private MockMvc mvc;

    @BeforeEach
    void setup() {
        mvc = MockMvcBuilders.webAppContextSetup(context)
                .apply(springSecurity())
                .build();
    }

    @Test
    void shouldRequireAuthentication() throws Exception {
        mvc.perform(get("/assistant/pending-returns"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void shouldReturnAnswerWithoutCaching() throws Exception {
        mvc.perform(get("/assistant/pending-returns")
                        .with(user("ricardo")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.pendingEventCount").value(0))
                .andExpect(jsonPath("$.materialTotals").isEmpty())
                .andExpect(header().string("Cache-Control", "no-store"));
    }

    @Test
    void shouldRejectLongSearch() throws Exception {
        mvc.perform(get("/assistant/pending-returns")
                        .with(user("ricardo"))
                        .param("numberSearch", "x".repeat(101)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void shouldExposeNoPostOperation() throws Exception {
        mvc.perform(post("/assistant/pending-returns")
                        .with(user("ricardo"))
                        .with(csrf()))
                .andExpect(status().isMethodNotAllowed());
    }

    @Configuration
    @EnableWebMvc
    @EnableWebSecurity
    static class TestConfiguration {

        @Bean
        QueryPendingReturnsUseCase query() {
            return new QueryPendingReturnsService(
                    search -> List.of(),
                    Clock.systemUTC()
            );
        }
    }
}
