package com.ricardo.materialsreturn.assistant.adapter.in.web;

import com.ricardo.materialsreturn.assistant.application.port.in.AskAssistantUseCase;
import com.ricardo.materialsreturn.configuration.SecurityConfiguration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.MediaType;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.junit.jupiter.web.SpringJUnitWebConfig;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.context.WebApplicationContext;
import org.springframework.web.servlet.config.annotation.EnableWebMvc;

import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.springframework.test.web.servlet.setup.MockMvcBuilders.webAppContextSetup;

@SpringJUnitWebConfig(classes = {
        SecurityConfiguration.class,
        AskAssistantController.class,
        AskAssistantWebTest.TestConfiguration.class
})
@TestPropertySource(properties = "assistant.ai.enabled=true")
class AskAssistantWebTest {

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private AskAssistantUseCase assistant;

    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        reset(assistant);
        mvc = webAppContextSetup(context)
                .apply(springSecurity())
                .build();
    }

    @Test
    void shouldRequireAuthentication() throws Exception {
        mvc.perform(post("/assistant/ask")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"question\":\"Quais pendencias existem?\"}"))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(assistant);
    }

    @Test
    void shouldRequireCsrf() throws Exception {
        mvc.perform(post("/assistant/ask")
                        .with(user("ricardo"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"question\":\"Quais pendencias existem?\"}"))
                .andExpect(status().isForbidden());

        verifyNoInteractions(assistant);
    }

    @Test
    void shouldAnswerAuthenticatedQuestion() throws Exception {
        when(assistant.ask("Quais pendencias existem?"))
                .thenReturn(new AskAssistantUseCase.Reply(
                        true, "Resposta de teste.", null));

        mvc.perform(post("/assistant/ask")
                        .with(user("ricardo"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"question\":\"Quais pendencias existem?\"}"))
                .andExpect(status().isOk())
                .andExpect(header().string("Cache-Control", "no-store"))
                .andExpect(jsonPath("$.supported").value(true))
                .andExpect(jsonPath("$.message").value("Resposta de teste."));

        verify(assistant).ask("Quais pendencias existem?");
        verifyNoMoreInteractions(assistant);
    }

    @Test
    void shouldRejectBlankQuestion() throws Exception {
        mvc.perform(post("/assistant/ask")
                        .with(user("ricardo"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"question\":\"   \"}"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(assistant);
    }

    @Test
    void shouldRejectLongQuestion() throws Exception {
        String body = "{\"question\":\"" + "a".repeat(1001) + "\"}";

        mvc.perform(post("/assistant/ask")
                        .with(user("ricardo"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(assistant);
    }

    @Test
    void shouldHideInternalFailureDetails() throws Exception {
        when(assistant.ask("Consultar"))
                .thenThrow(new IllegalStateException(
                        "Detalhe interno que nao deve aparecer."));

        mvc.perform(post("/assistant/ask")
                        .with(user("ricardo"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"question\":\"Consultar\"}"))
                .andExpect(status().isServiceUnavailable())
                .andExpect(header().string("Cache-Control", "no-store"))
                .andExpect(jsonPath("$.detail").value(
                        "O assistente esta indisponivel. Tente novamente mais tarde."));
    }

    @Configuration
    @EnableWebMvc
    @EnableWebSecurity
    static class TestConfiguration {

        @Bean
        AskAssistantUseCase assistant() {
            return mock(AskAssistantUseCase.class);
        }
    }
}
