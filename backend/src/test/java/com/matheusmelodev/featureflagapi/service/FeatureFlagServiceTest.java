package com.matheusmelodev.featureflagapi.service;

import com.matheusmelodev.featureflagapi.domain.entity.FeatureFlag;
import com.matheusmelodev.featureflagapi.domain.entity.HistoricoAlteracao;
import com.matheusmelodev.featureflagapi.domain.enums.MotivoAvaliacao;
import com.matheusmelodev.featureflagapi.dto.request.AtivacaoRequest;
import com.matheusmelodev.featureflagapi.dto.request.FeatureFlagRequest;
import com.matheusmelodev.featureflagapi.exception.ConflitoDeDadosException;
import com.matheusmelodev.featureflagapi.exception.RecursoNaoEncontradoException;
import com.matheusmelodev.featureflagapi.repository.FeatureFlagRepository;
import com.matheusmelodev.featureflagapi.repository.HistoricoAlteracaoRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import tools.jackson.databind.ObjectMapper;

import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class FeatureFlagServiceTest {

    @Mock
    private FeatureFlagRepository featureFlagRepository;

    @Mock
    private HistoricoAlteracaoRepository historicoRepository;

    @Mock
    private ObjectMapper objectMapper;

    @InjectMocks
    private FeatureFlagService service;

    private FeatureFlagRequest request;

    @BeforeEach
    void configurar() {
        request = new FeatureFlagRequest("novo-checkout", true, 25, Set.of("vip-1"), "Descrição da flag");
    }

    @Test
    @DisplayName("Deve criar a flag e registrar o estado posterior no histórico")
    void deveCriarERegistrarHistorico() {
        // ARRANGE
        when(featureFlagRepository.existsByChave(request.chave())).thenReturn(false);
        when(objectMapper.writeValueAsString(any())).thenReturn("estado-json");

        // ACT
        var resposta = service.criar(request);

        // ASSERT
        assertEquals(request.chave(), resposta.chave());
        assertEquals(request.ativa(), resposta.ativa());
        assertEquals(request.percentualRollout(), resposta.percentualRollout());
        verify(featureFlagRepository).save(any(FeatureFlag.class));
        ArgumentCaptor<HistoricoAlteracao> captor = ArgumentCaptor.forClass(HistoricoAlteracao.class);
        verify(historicoRepository).save(captor.capture());
        assertNull(captor.getValue().getEstadoAntes());
        assertEquals("estado-json", captor.getValue().getEstadoDepois());
        assertNotNull(captor.getValue().getFeatureFlag());
    }

    @Test
    @DisplayName("Deve lançar 409 ao criar chave duplicada")
    void deveLancar409ParaChaveDuplicada() {
        // ARRANGE
        when(featureFlagRepository.existsByChave(request.chave())).thenReturn(true);

        // ACT
        ConflitoDeDadosException excecao = assertThrows(
                ConflitoDeDadosException.class,
                () -> service.criar(request));

        // ASSERT
        assertEquals("Já existe uma feature flag com a chave: novo-checkout", excecao.getMessage());
        verify(featureFlagRepository, never()).save(any());
        verify(historicoRepository, never()).save(any());
    }

    @Test
    @DisplayName("Deve listar flags convertidas para response")
    void deveListarFlags() {
        // ARRANGE
        when(featureFlagRepository.findAll()).thenReturn(List.of(new FeatureFlag("flag-a", true, 100, Set.of(), "Descrição da flag")));

        // ACT
        var resposta = service.listar();

        // ASSERT
        assertEquals(1, resposta.size());
        assertEquals("flag-a", resposta.getFirst().chave());
    }

    @Test
    @DisplayName("Deve buscar flag existente pela chave")
    void deveBuscarFlagPorChave() {
        // ARRANGE
        FeatureFlag flag = new FeatureFlag("novo-checkout", true, 50, Set.of("vip-1"), "Descrição da flag");
        when(featureFlagRepository.findByChave("novo-checkout")).thenReturn(Optional.of(flag));

        // ACT
        var resposta = service.buscar("novo-checkout");

        // ASSERT
        assertEquals("novo-checkout", resposta.chave());
        assertTrue(resposta.ativa());
        assertEquals(50, resposta.percentualRollout());
        assertEquals(Set.of("vip-1"), resposta.usuariosVip());
    }

    @Test
    @DisplayName("Deve lançar 404 quando a flag não existe na busca")
    void deveLancar404QuandoNaoEncontrada() {
        // ARRANGE
        when(featureFlagRepository.findByChave("inexistente")).thenReturn(Optional.empty());

        // ACT
        RecursoNaoEncontradoException excecao = assertThrows(
                RecursoNaoEncontradoException.class,
                () -> service.buscar("inexistente"));

        // ASSERT
        assertEquals("Feature flag não encontrada: inexistente", excecao.getMessage());
    }

    @Test
    @DisplayName("Deve atualizar a flag e registrar estados antes e depois")
    void deveAtualizarERegistrarHistorico() {
        // ARRANGE
        FeatureFlag flag = new FeatureFlag("novo-checkout", false, 10, Set.of(), "Descrição da flag");
        when(featureFlagRepository.findByChave("novo-checkout")).thenReturn(Optional.of(flag));
        when(objectMapper.writeValueAsString(any())).thenReturn("estado-antes", "estado-depois");

        // ACT
        var resposta = service.atualizar("novo-checkout", request);

        // ASSERT
        assertEquals(25, resposta.percentualRollout());
        assertEquals(Set.of("vip-1"), resposta.usuariosVip());
        ArgumentCaptor<HistoricoAlteracao> captor = ArgumentCaptor.forClass(HistoricoAlteracao.class);
        verify(historicoRepository).save(captor.capture());
        assertEquals("estado-antes", captor.getValue().getEstadoAntes());
        assertEquals("estado-depois", captor.getValue().getEstadoDepois());
    }

    @Test
    @DisplayName("Deve lançar 404 ao atualizar flag inexistente")
    void deveLancar404AoAtualizarFlagInexistente() {
        // ARRANGE
        when(featureFlagRepository.findByChave("inexistente")).thenReturn(Optional.empty());

        // ACT
        RecursoNaoEncontradoException excecao = assertThrows(
                RecursoNaoEncontradoException.class,
                () -> service.atualizar("inexistente", request));

        // ASSERT
        assertEquals("Feature flag não encontrada: inexistente", excecao.getMessage());
        verify(historicoRepository, never()).save(any());
    }

    @Test
    @DisplayName("Deve lançar conflito quando chave da URL e do corpo divergem")
    void deveLancar409ParaChavesDivergentes() {
        // ARRANGE
        FeatureFlag flag = new FeatureFlag("chave-url", true, 10, Set.of(), "Descrição da flag");
        when(featureFlagRepository.findByChave("chave-url")).thenReturn(Optional.of(flag));

        // ACT
        ConflitoDeDadosException excecao = assertThrows(
                ConflitoDeDadosException.class,
                () -> service.atualizar("chave-url", request));

        // ASSERT
        assertEquals("A chave do corpo deve ser igual à chave da URL", excecao.getMessage());
        verify(objectMapper, never()).writeValueAsString(any());
        verify(historicoRepository, never()).save(any());
    }

    @Test
    @DisplayName("Deve alterar ativação e registrar histórico")
    void deveAlterarAtivacaoERegistrarHistorico() {
        // ARRANGE
        FeatureFlag flag = new FeatureFlag("novo-checkout", true, 25, Set.of(), "Descrição da flag");
        when(featureFlagRepository.findByChave("novo-checkout")).thenReturn(Optional.of(flag));
        when(objectMapper.writeValueAsString(any())).thenReturn("estado-antes", "estado-depois");

        // ACT
        var resposta = service.alterarAtivacao("novo-checkout", new AtivacaoRequest(false));

        // ASSERT
        assertEquals(false, resposta.ativa());
        verify(historicoRepository).save(any(HistoricoAlteracao.class));
    }

    @Test
    @DisplayName("Deve lançar 404 ao alterar ativação de flag inexistente")
    void deveLancar404AoAlterarAtivacaoDeFlagInexistente() {
        // ARRANGE
        when(featureFlagRepository.findByChave("inexistente")).thenReturn(Optional.empty());

        // ACT
        RecursoNaoEncontradoException excecao = assertThrows(
                RecursoNaoEncontradoException.class,
                () -> service.alterarAtivacao("inexistente", new AtivacaoRequest(false)));

        // ASSERT
        assertEquals("Feature flag não encontrada: inexistente", excecao.getMessage());
        verify(historicoRepository, never()).save(any());
    }

    @Test
    @DisplayName("Deve excluir o histórico antes de remover a flag")
    void deveRemoverHistoricoAntesDaFlag() {
        // ARRANGE
        FeatureFlag flag = new FeatureFlag("novo-checkout", true, 25, Set.of(), "Descrição da flag");
        when(featureFlagRepository.findByChave("novo-checkout")).thenReturn(Optional.of(flag));

        // ACT
        service.remover("novo-checkout");

        // ASSERT
        InOrder ordem = inOrder(historicoRepository, featureFlagRepository);
        ordem.verify(historicoRepository).deleteByFeatureFlag(flag);
        ordem.verify(featureFlagRepository).delete(flag);
    }

    @Test
    @DisplayName("Deve lançar 404 ao remover flag inexistente")
    void deveLancar404AoRemoverFlagInexistente() {
        // ARRANGE
        when(featureFlagRepository.findByChave("inexistente")).thenReturn(Optional.empty());

        // ACT
        RecursoNaoEncontradoException excecao = assertThrows(
                RecursoNaoEncontradoException.class,
                () -> service.remover("inexistente"));

        // ASSERT
        assertEquals("Feature flag não encontrada: inexistente", excecao.getMessage());
        verify(historicoRepository, never()).deleteByFeatureFlag(any());
        verify(featureFlagRepository, never()).delete(any());
    }

    @Test
    @DisplayName("Deve avaliar a flag delegando o cálculo ao avaliador")
    void deveAvaliarFlagDelegandoAoAvaliador() {
        // ARRANGE
        FeatureFlag flag = new FeatureFlag("novo-checkout", true, 0, Set.of("vip-1"), "Descrição da flag");
        when(featureFlagRepository.findByChave("novo-checkout")).thenReturn(Optional.of(flag));

        // ACT
        var resposta = service.avaliar("novo-checkout", "vip-1");

        // ASSERT
        assertEquals("novo-checkout", resposta.chave());
        assertEquals("vip-1", resposta.usuarioId());
        assertTrue(resposta.habilitada());
        assertEquals(MotivoAvaliacao.USUARIO_VIP, resposta.motivo());
        assertNull(resposta.bucket());
    }

    @Test
    @DisplayName("Deve lançar 404 ao avaliar flag inexistente")
    void deveLancar404AoAvaliarFlagInexistente() {
        // ARRANGE
        when(featureFlagRepository.findByChave("inexistente")).thenReturn(Optional.empty());

        // ACT
        RecursoNaoEncontradoException excecao = assertThrows(
                RecursoNaoEncontradoException.class,
                () -> service.avaliar("inexistente", "usuario-123"));

        // ASSERT
        assertEquals("Feature flag não encontrada: inexistente", excecao.getMessage());
    }

    @Test
    @DisplayName("Deve retornar o histórico de alterações da flag")
    void deveRetornarHistoricoOrdenadoDaFlag() {
        // ARRANGE
        FeatureFlag flag = new FeatureFlag("novo-checkout", true, 25, Set.of(), "Descrição da flag");
        HistoricoAlteracao registro = new HistoricoAlteracao(flag, null, "estado-inicial");
        when(featureFlagRepository.findByChave("novo-checkout")).thenReturn(Optional.of(flag));
        when(historicoRepository.findByFeatureFlagOrderByCriadoEmDesc(flag)).thenReturn(List.of(registro));

        // ACT
        var resposta = service.historico("novo-checkout");

        // ASSERT
        assertEquals(1, resposta.size());
        assertNull(resposta.getFirst().estadoAntes());
        assertEquals("estado-inicial", resposta.getFirst().estadoDepois());
        assertNotNull(resposta.getFirst().criadoEm());
    }

    @Test
    @DisplayName("Deve lançar 404 ao consultar histórico de flag inexistente")
    void deveLancar404AoConsultarHistoricoDeFlagInexistente() {
        // ARRANGE
        when(featureFlagRepository.findByChave("inexistente")).thenReturn(Optional.empty());

        // ACT
        RecursoNaoEncontradoException excecao = assertThrows(
                RecursoNaoEncontradoException.class,
                () -> service.historico("inexistente"));

        // ASSERT
        assertEquals("Feature flag não encontrada: inexistente", excecao.getMessage());
        verify(historicoRepository, never()).findByFeatureFlagOrderByCriadoEmDesc(any());
    }
}
