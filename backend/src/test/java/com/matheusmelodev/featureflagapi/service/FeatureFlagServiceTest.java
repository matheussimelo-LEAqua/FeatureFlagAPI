package com.matheusmelodev.featureflagapi.service;

import com.matheusmelodev.featureflagapi.domain.entity.FeatureFlag;
import com.matheusmelodev.featureflagapi.domain.entity.HistoricoAlteracao;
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
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.lenient;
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
    void configurar() throws Exception {
        request = new FeatureFlagRequest("novo-checkout", true, 25, Set.of("vip-1"));
        lenient().when(objectMapper.writeValueAsString(any())).thenReturn("estado-json");
    }

    @Test
    @DisplayName("Deve criar a flag e registrar o estado posterior no histórico")
    void deveCriarERegistrarHistorico() {
        // ARRANGE
        when(featureFlagRepository.existsByChave(request.chave())).thenReturn(false);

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
    @DisplayName("Deve atualizar a flag e registrar estados antes e depois")
    void deveAtualizarERegistrarHistorico() throws Exception {
        // ARRANGE
        FeatureFlag flag = new FeatureFlag("novo-checkout", false, 10, Set.of());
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
    @DisplayName("Deve alterar ativação e registrar histórico")
    void deveAlterarAtivacaoERegistrarHistorico() throws Exception {
        // ARRANGE
        FeatureFlag flag = new FeatureFlag("novo-checkout", true, 25, Set.of());
        when(featureFlagRepository.findByChave("novo-checkout")).thenReturn(Optional.of(flag));
        when(objectMapper.writeValueAsString(any())).thenReturn("estado-antes", "estado-depois");

        // ACT
        var resposta = service.alterarAtivacao("novo-checkout", new AtivacaoRequest(false));

        // ASSERT
        assertEquals(false, resposta.ativa());
        verify(historicoRepository).save(any(HistoricoAlteracao.class));
    }

    @Test
    @DisplayName("Deve listar flags convertidas para response")
    void deveListarFlags() {
        // ARRANGE
        when(featureFlagRepository.findAll()).thenReturn(List.of(new FeatureFlag("flag-a", true, 100, Set.of())));

        // ACT
        var resposta = service.listar();

        // ASSERT
        assertEquals(1, resposta.size());
        assertEquals("flag-a", resposta.getFirst().chave());
    }

    @Test
    @DisplayName("Deve lançar 404 quando a flag não existe")
    void deveLancar404QuandoNaoEncontrada() {
        // ARRANGE
        when(featureFlagRepository.findByChave("inexistente")).thenReturn(Optional.empty());

        // ACT e ASSERT
        assertThrows(RecursoNaoEncontradoException.class, () -> service.buscar("inexistente"));
    }

    @Test
    @DisplayName("Deve lançar 409 ao criar chave duplicada")
    void deveLancar409ParaChaveDuplicada() {
        // ARRANGE
        when(featureFlagRepository.existsByChave(request.chave())).thenReturn(true);

        // ACT e ASSERT
        assertThrows(ConflitoDeDadosException.class, () -> service.criar(request));
        verify(featureFlagRepository, never()).save(any());
        verify(historicoRepository, never()).save(any());
    }

    @Test
    @DisplayName("Deve lançar conflito quando chave da URL e do corpo divergem")
    void deveLancar409ParaChavesDivergentes() {
        // ARRANGE
        FeatureFlag flag = new FeatureFlag("chave-url", true, 10, Set.of());
        when(featureFlagRepository.findByChave("chave-url")).thenReturn(Optional.of(flag));

        // ACT e ASSERT
        assertThrows(ConflitoDeDadosException.class,
                () -> service.atualizar("chave-url", request));
        verify(historicoRepository, never()).save(any());
    }
}
