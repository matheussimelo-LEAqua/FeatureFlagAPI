package com.matheusmelodev.featureflagapi.controller;

import com.matheusmelodev.featureflagapi.domain.enums.MotivoAvaliacao;
import com.matheusmelodev.featureflagapi.dto.request.AtivacaoRequest;
import com.matheusmelodev.featureflagapi.dto.request.FeatureFlagRequest;
import com.matheusmelodev.featureflagapi.dto.response.AvaliacaoResponse;
import com.matheusmelodev.featureflagapi.dto.response.FeatureFlagResponse;
import com.matheusmelodev.featureflagapi.dto.response.HistoricoAlteracaoResponse;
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
import org.springframework.test.web.servlet.ResultActions;
import tools.jackson.databind.ObjectMapper;

import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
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
        FeatureFlagRequest request = new FeatureFlagRequest("novo-checkout", true, 25, Set.of("vip-1"), "Descrição da flag");
        FeatureFlagResponse response = new FeatureFlagResponse(id, "novo-checkout", true, 25, Set.of("vip-1"), "Descrição da flag");
        when(service.criar(any(FeatureFlagRequest.class))).thenReturn(response);

        // ACT
        ResultActions resultado = mockMvc.perform(post("/api/feature-flags")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)));

        // ASSERT
        resultado.andExpect(status().isCreated())
                .andExpect(header().string("Location", "http://localhost/api/feature-flags/novo-checkout"))
                .andExpect(jsonPath("$.id").value(id.toString()))
                .andExpect(jsonPath("$.chave").value("novo-checkout"))
                .andExpect(jsonPath("$.percentualRollout").value(25));
        verify(service).criar(any(FeatureFlagRequest.class));
    }

    @Test
    @DisplayName("Deve rejeitar payload inválido ao criar sem chamar o service")
    void deveRetornar400SemChamarService() throws Exception {
        // ARRANGE
        String payload = """
                {"chave":"INVALIDA","ativa":null,"percentualRollout":101,"usuariosVip":[""]}
                """;

        // ACT
        ResultActions resultado = mockMvc.perform(post("/api/feature-flags")
                .contentType(MediaType.APPLICATION_JSON)
                .content(payload));

        // ASSERT
        resultado.andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.mensagem").exists())
                .andExpect(jsonPath("$.timestamp").exists());
        verify(service, never()).criar(any(FeatureFlagRequest.class));
    }

    @Test
    @DisplayName("Deve retornar 400 para JSON malformado sem chamar o service")
    void deveRetornar400ParaJsonMalformado() throws Exception {
        // ARRANGE
        String payloadMalformado = """
                {"chave":"novo-checkout","ativa":"invalido"
                """;

        // ACT
        ResultActions resultado = mockMvc.perform(post("/api/feature-flags")
                .contentType(MediaType.APPLICATION_JSON)
                .content(payloadMalformado));

        // ASSERT
        resultado.andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.mensagem").exists())
                .andExpect(jsonPath("$.timestamp").exists());
        verify(service, never()).criar(any(FeatureFlagRequest.class));
    }

    @Test
    @DisplayName("Deve traduzir chave duplicada ao criar para 409")
    void deveTratar409() throws Exception {
        // ARRANGE
        FeatureFlagRequest request = new FeatureFlagRequest("novo-checkout", true, 25, Set.of(), "Descrição da flag");
        when(service.criar(any(FeatureFlagRequest.class)))
                .thenThrow(new ConflitoDeDadosException("Já existe uma feature flag com a chave: novo-checkout"));

        // ACT
        ResultActions resultado = mockMvc.perform(post("/api/feature-flags")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)));

        // ASSERT
        resultado.andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.mensagem").value("Já existe uma feature flag com a chave: novo-checkout"));
        verify(service).criar(eq(request));
    }

    @Test
    @DisplayName("Deve listar flags com 200")
    void deveListarComSucesso() throws Exception {
        // ARRANGE
        when(service.listar()).thenReturn(List.of(
                new FeatureFlagResponse(null, "novo-checkout", true, 100, Set.of(), "Descrição da flag")));

        // ACT
        ResultActions resultado = mockMvc.perform(get("/api/feature-flags"));

        // ASSERT
        resultado.andExpect(status().isOk())
                .andExpect(jsonPath("$[0].chave").value("novo-checkout"));
        verify(service).listar();
    }

    @Test
    @DisplayName("Deve buscar flag por chave com 200")
    void deveBuscarPorChaveComSucesso() throws Exception {
        // ARRANGE
        UUID id = UUID.randomUUID();
        FeatureFlagResponse response = new FeatureFlagResponse(id, "novo-checkout", true, 50, Set.of("vip-1"), "Descrição da flag");
        when(service.buscar("novo-checkout")).thenReturn(response);

        // ACT
        ResultActions resultado = mockMvc.perform(get("/api/feature-flags/novo-checkout"));

        // ASSERT
        resultado.andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id.toString()))
                .andExpect(jsonPath("$.chave").value("novo-checkout"))
                .andExpect(jsonPath("$.ativa").value(true))
                .andExpect(jsonPath("$.percentualRollout").value(50));
        verify(service).buscar("novo-checkout");
    }

    @Test
    @DisplayName("Deve traduzir recurso inexistente ao buscar para 404")
    void deveTratar404() throws Exception {
        // ARRANGE
        when(service.buscar("inexistente"))
                .thenThrow(new RecursoNaoEncontradoException("Feature flag não encontrada: inexistente"));

        // ACT
        ResultActions resultado = mockMvc.perform(get("/api/feature-flags/inexistente"));

        // ASSERT
        resultado.andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.mensagem").value("Feature flag não encontrada: inexistente"));
        verify(service).buscar("inexistente");
    }

    @Test
    @DisplayName("Deve atualizar flag com 200")
    void deveAtualizarComSucesso() throws Exception {
        // ARRANGE
        UUID id = UUID.randomUUID();
        FeatureFlagRequest request = new FeatureFlagRequest("novo-checkout", true, 75, Set.of("vip-1"), "Descrição da flag");
        FeatureFlagResponse response = new FeatureFlagResponse(id, "novo-checkout", true, 75, Set.of("vip-1"), "Descrição da flag");
        when(service.atualizar(eq("novo-checkout"), eq(request))).thenReturn(response);

        // ACT
        ResultActions resultado = mockMvc.perform(put("/api/feature-flags/novo-checkout")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)));

        // ASSERT
        resultado.andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id.toString()))
                .andExpect(jsonPath("$.chave").value("novo-checkout"))
                .andExpect(jsonPath("$.percentualRollout").value(75));
        verify(service).atualizar("novo-checkout", request);
    }

    @Test
    @DisplayName("Deve retornar 400 ao atualizar com payload inválido sem chamar o service")
    void deveRetornar400AoAtualizarComPayloadInvalido() throws Exception {
        // ARRANGE
        String payloadInvalido = """
                {"chave":"INVALIDA","ativa":null,"percentualRollout":150,"usuariosVip":[""]}
                """;

        // ACT
        ResultActions resultado = mockMvc.perform(put("/api/feature-flags/novo-checkout")
                .contentType(MediaType.APPLICATION_JSON)
                .content(payloadInvalido));

        // ASSERT
        resultado.andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.mensagem").exists())
                .andExpect(jsonPath("$.timestamp").exists());
        verify(service, never()).atualizar(any(), any());
    }

    @Test
    @DisplayName("Deve retornar 404 ao atualizar flag inexistente")
    void deveRetornar404AoAtualizarFlagInexistente() throws Exception {
        // ARRANGE
        FeatureFlagRequest request = new FeatureFlagRequest("inexistente", true, 50, Set.of(), "Descrição da flag");
        when(service.atualizar(eq("inexistente"), eq(request)))
                .thenThrow(new RecursoNaoEncontradoException("Feature flag não encontrada: inexistente"));

        // ACT
        ResultActions resultado = mockMvc.perform(put("/api/feature-flags/inexistente")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)));

        // ASSERT
        resultado.andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.mensagem").value("Feature flag não encontrada: inexistente"));
        verify(service).atualizar("inexistente", request);
    }

    @Test
    @DisplayName("Deve retornar 409 ao atualizar com chave incompatível")
    void deveRetornar409AoAtualizarComChaveIncompativel() throws Exception {
        // ARRANGE
        FeatureFlagRequest request = new FeatureFlagRequest("outra-chave", true, 50, Set.of(), "Descrição da flag");
        when(service.atualizar(eq("novo-checkout"), eq(request)))
                .thenThrow(new ConflitoDeDadosException("A chave do corpo deve ser igual à chave da URL"));

        // ACT
        ResultActions resultado = mockMvc.perform(put("/api/feature-flags/novo-checkout")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)));

        // ASSERT
        resultado.andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.mensagem").value("A chave do corpo deve ser igual à chave da URL"));
        verify(service).atualizar("novo-checkout", request);
    }

    @Test
    @DisplayName("Deve alterar ativação da flag com 200")
    void deveAlterarAtivacaoComSucesso() throws Exception {
        // ARRANGE
        UUID id = UUID.randomUUID();
        AtivacaoRequest request = new AtivacaoRequest(false);
        FeatureFlagResponse response = new FeatureFlagResponse(id, "novo-checkout", false, 25, Set.of(), "Descrição da flag");
        when(service.alterarAtivacao(eq("novo-checkout"), eq(request))).thenReturn(response);

        // ACT
        ResultActions resultado = mockMvc.perform(patch("/api/feature-flags/novo-checkout/ativacao")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)));

        // ASSERT
        resultado.andExpect(status().isOk())
                .andExpect(jsonPath("$.chave").value("novo-checkout"))
                .andExpect(jsonPath("$.ativa").value(false));
        verify(service).alterarAtivacao("novo-checkout", request);
    }

    @Test
    @DisplayName("Deve retornar 400 ao alterar ativação com payload inválido sem chamar o service")
    void deveRetornar400AoAlterarAtivacaoComPayloadInvalido() throws Exception {
        // ARRANGE
        String payloadInvalido = """
                {"ativa":null}
                """;

        // ACT
        ResultActions resultado = mockMvc.perform(patch("/api/feature-flags/novo-checkout/ativacao")
                .contentType(MediaType.APPLICATION_JSON)
                .content(payloadInvalido));

        // ASSERT
        resultado.andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.mensagem").exists())
                .andExpect(jsonPath("$.timestamp").exists());
        verify(service, never()).alterarAtivacao(any(), any());
    }

    @Test
    @DisplayName("Deve retornar 404 ao alterar ativação de flag inexistente")
    void deveRetornar404AoAlterarAtivacaoDeFlagInexistente() throws Exception {
        // ARRANGE
        AtivacaoRequest request = new AtivacaoRequest(true);
        when(service.alterarAtivacao(eq("inexistente"), eq(request)))
                .thenThrow(new RecursoNaoEncontradoException("Feature flag não encontrada: inexistente"));

        // ACT
        ResultActions resultado = mockMvc.perform(patch("/api/feature-flags/inexistente/ativacao")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)));

        // ASSERT
        resultado.andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.mensagem").value("Feature flag não encontrada: inexistente"));
        verify(service).alterarAtivacao("inexistente", request);
    }

    @Test
    @DisplayName("Deve remover flag com 204")
    void deveRemoverComSucesso() throws Exception {
        // ARRANGE
        doNothing().when(service).remover("novo-checkout");

        // ACT
        ResultActions resultado = mockMvc.perform(delete("/api/feature-flags/novo-checkout"));

        // ASSERT
        resultado.andExpect(status().isNoContent());
        verify(service).remover("novo-checkout");
    }

    @Test
    @DisplayName("Deve retornar 404 ao remover flag inexistente")
    void deveRetornar404AoRemoverFlagInexistente() throws Exception {
        // ARRANGE
        doThrow(new RecursoNaoEncontradoException("Feature flag não encontrada: inexistente"))
                .when(service).remover("inexistente");

        // ACT
        ResultActions resultado = mockMvc.perform(delete("/api/feature-flags/inexistente"));

        // ASSERT
        resultado.andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.mensagem").value("Feature flag não encontrada: inexistente"));
        verify(service).remover("inexistente");
    }

    @Test
    @DisplayName("Deve avaliar acesso do usuário com 200")
    void deveAvaliarComSucesso() throws Exception {
        // ARRANGE
        AvaliacaoResponse response = new AvaliacaoResponse(
                "novo-checkout", "usuario-123", true, MotivoAvaliacao.USUARIO_VIP, null);
        when(service.avaliar("novo-checkout", "usuario-123")).thenReturn(response);

        // ACT
        ResultActions resultado = mockMvc.perform(get("/api/feature-flags/novo-checkout/avaliacoes")
                .param("usuarioId", "usuario-123"));

        // ASSERT
        resultado.andExpect(status().isOk())
                .andExpect(jsonPath("$.chave").value("novo-checkout"))
                .andExpect(jsonPath("$.usuarioId").value("usuario-123"))
                .andExpect(jsonPath("$.habilitada").value(true))
                .andExpect(jsonPath("$.motivo").value("USUARIO_VIP"));
        verify(service).avaliar("novo-checkout", "usuario-123");
    }

    @Test
    @DisplayName("Deve retornar 400 na avaliação quando usuarioId estiver ausente sem chamar o service")
    void deveRetornar400QuandoUsuarioIdAusenteNaAvaliacao() throws Exception {
        // ARRANGE
        String url = "/api/feature-flags/novo-checkout/avaliacoes";

        // ACT
        ResultActions resultado = mockMvc.perform(get(url));

        // ASSERT
        resultado.andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.mensagem").exists())
                .andExpect(jsonPath("$.timestamp").exists());
        verify(service, never()).avaliar(any(), any());
    }

    @Test
    @DisplayName("Deve retornar 400 na avaliação quando usuarioId estiver em branco sem chamar o service")
    void deveRetornar400QuandoUsuarioIdEmBrancoNaAvaliacao() throws Exception {
        // ARRANGE
        String usuarioEmBranco = "   ";

        // ACT
        ResultActions resultado = mockMvc.perform(get("/api/feature-flags/novo-checkout/avaliacoes")
                .param("usuarioId", usuarioEmBranco));

        // ASSERT
        resultado.andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.mensagem").exists())
                .andExpect(jsonPath("$.timestamp").exists());
        verify(service, never()).avaliar(any(), any());
    }

    @Test
    @DisplayName("Deve retornar 404 ao avaliar flag inexistente")
    void deveRetornar404AoAvaliarFlagInexistente() throws Exception {
        // ARRANGE
        when(service.avaliar("inexistente", "usuario-123"))
                .thenThrow(new RecursoNaoEncontradoException("Feature flag não encontrada: inexistente"));

        // ACT
        ResultActions resultado = mockMvc.perform(get("/api/feature-flags/inexistente/avaliacoes")
                .param("usuarioId", "usuario-123"));

        // ASSERT
        resultado.andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.mensagem").value("Feature flag não encontrada: inexistente"));
        verify(service).avaliar("inexistente", "usuario-123");
    }

    @Test
    @DisplayName("Deve consultar histórico da flag com 200")
    void deveConsultarHistoricoComSucesso() throws Exception {
        // ARRANGE
        UUID historicoId = UUID.randomUUID();
        Instant criadoEm = Instant.parse("2026-11-22T12:00:00Z");
        HistoricoAlteracaoResponse registro = new HistoricoAlteracaoResponse(
                historicoId, null, "{\"ativa\":true}", criadoEm);
        when(service.historico("novo-checkout")).thenReturn(List.of(registro));

        // ACT
        ResultActions resultado = mockMvc.perform(get("/api/feature-flags/novo-checkout/historico"));

        // ASSERT
        resultado.andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(historicoId.toString()))
                .andExpect(jsonPath("$[0].estadoDepois").value("{\"ativa\":true}"));
        verify(service).historico("novo-checkout");
    }

    @Test
    @DisplayName("Deve retornar 404 ao consultar histórico de flag inexistente")
    void deveRetornar404AoConsultarHistoricoDeFlagInexistente() throws Exception {
        // ARRANGE
        when(service.historico("inexistente"))
                .thenThrow(new RecursoNaoEncontradoException("Feature flag não encontrada: inexistente"));

        // ACT
        ResultActions resultado = mockMvc.perform(get("/api/feature-flags/inexistente/historico"));

        // ASSERT
        resultado.andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.mensagem").value("Feature flag não encontrada: inexistente"));
        verify(service).historico("inexistente");
    }
}
