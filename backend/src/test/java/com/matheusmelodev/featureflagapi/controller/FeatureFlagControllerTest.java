package com.matheusmelodev.featureflagapi.controller;

import com.matheusmelodev.featureflagapi.dto.request.FeatureFlagRequest;
import com.matheusmelodev.featureflagapi.dto.response.FeatureFlagResponse;
import com.matheusmelodev.featureflagapi.exception.ConflitoDeDadosException;
import com.matheusmelodev.featureflagapi.exception.GlobalExceptionHandler;
import com.matheusmelodev.featureflagapi.exception.RecursoNaoEncontradoException;
import com.matheusmelodev.featureflagapi.service.FeatureFlagService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import tools.jackson.databind.ObjectMapper;

import java.util.Set;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(FeatureFlagController.class)
@Import(GlobalExceptionHandler.class)
class FeatureFlagControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private FeatureFlagService service;

    @Test
    @DisplayName("Deve criar flag com 201 e header Location")
    void deveCriarComLocation() throws Exception {
        // ARRANGE
        UUID id = UUID.randomUUID();
        FeatureFlagRequest request = new FeatureFlagRequest("novo-checkout", true, 25, Set.of("vip-1"));
        FeatureFlagResponse response = new FeatureFlagResponse(id, "novo-checkout", true, 25, Set.of("vip-1"));
        when(service.criar(any(FeatureFlagRequest.class))).thenReturn(response);

        // ACT e ASSERT
        mockMvc.perform(post("/api/feature-flags")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "http://localhost/api/feature-flags/novo-checkout"))
                .andExpect(jsonPath("$.id").value(id.toString()))
                .andExpect(jsonPath("$.chave").value("novo-checkout"))
                .andExpect(jsonPath("$.percentualRollout").value(25));
        verify(service).criar(any(FeatureFlagRequest.class));
    }

    @Test
    @DisplayName("Deve listar flags com 200")
    void deveListarComSucesso() throws Exception {
        // ARRANGE
        when(service.listar()).thenReturn(java.util.List.of(
                new FeatureFlagResponse(null, "novo-checkout", true, 100, Set.of())));

        // ACT e ASSERT
        mockMvc.perform(get("/api/feature-flags"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].chave").value("novo-checkout"));
    }

    @Test
    @DisplayName("Deve rejeitar payload inválido sem chamar o service")
    void deveRetornar400SemChamarService() throws Exception {
        // ARRANGE
        String payload = """
                {"chave":"INVALIDA","ativa":null,"percentualRollout":101,"usuariosVip":[""]}
                """;

        // ACT e ASSERT
        mockMvc.perform(post("/api/feature-flags")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.mensagem").exists())
                .andExpect(jsonPath("$.timestamp").exists());
        verify(service, never()).criar(any(FeatureFlagRequest.class));
    }

    @Test
    @DisplayName("Deve traduzir recurso inexistente para 404")
    void deveTratar404() throws Exception {
        // ARRANGE
        when(service.buscar("inexistente"))
                .thenThrow(new RecursoNaoEncontradoException("Feature flag não encontrada: inexistente"));

        // ACT e ASSERT
        mockMvc.perform(get("/api/feature-flags/inexistente"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.mensagem").value("Feature flag não encontrada: inexistente"));
    }

    @Test
    @DisplayName("Deve traduzir chave duplicada para 409")
    void deveTratar409() throws Exception {
        // ARRANGE
        FeatureFlagRequest request = new FeatureFlagRequest("novo-checkout", true, 25, Set.of());
        when(service.criar(any(FeatureFlagRequest.class)))
                .thenThrow(new ConflitoDeDadosException("Já existe uma feature flag com a chave: novo-checkout"));

        // ACT e ASSERT
        mockMvc.perform(post("/api/feature-flags")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.mensagem").value("Já existe uma feature flag com a chave: novo-checkout"));
        verify(service).criar(eq(request));
    }
}
