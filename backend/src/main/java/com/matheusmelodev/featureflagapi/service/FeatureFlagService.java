package com.matheusmelodev.featureflagapi.service;

import com.matheusmelodev.featureflagapi.domain.entity.FeatureFlag;
import com.matheusmelodev.featureflagapi.domain.entity.HistoricoAlteracao;
import com.matheusmelodev.featureflagapi.dto.request.AtivacaoRequest;
import com.matheusmelodev.featureflagapi.dto.request.FeatureFlagRequest;
import com.matheusmelodev.featureflagapi.dto.response.AvaliacaoResponse;
import com.matheusmelodev.featureflagapi.dto.response.FeatureFlagResponse;
import com.matheusmelodev.featureflagapi.dto.response.HistoricoAlteracaoResponse;
import com.matheusmelodev.featureflagapi.exception.ConflitoDeDadosException;
import com.matheusmelodev.featureflagapi.exception.RecursoNaoEncontradoException;
import com.matheusmelodev.featureflagapi.repository.FeatureFlagRepository;
import com.matheusmelodev.featureflagapi.repository.HistoricoAlteracaoRepository;
import com.matheusmelodev.featureflagapi.service.calculos.AvaliadorFeatureFlag;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.ObjectMapper;

import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class FeatureFlagService {
    private final FeatureFlagRepository featureFlagRepository;
    private final HistoricoAlteracaoRepository historicoRepository;
    private final ObjectMapper objectMapper;
    private final AvaliadorFeatureFlag avaliador = new AvaliadorFeatureFlag();

    @Transactional
    public FeatureFlagResponse criar(FeatureFlagRequest request) {
        if (featureFlagRepository.existsByChave(request.chave())) {
            throw new ConflitoDeDadosException("Já existe uma feature flag com a chave: " + request.chave());
        }
        FeatureFlag flag = new FeatureFlag(request.chave(), request.ativa(), request.percentualRollout(), request.usuariosVipOrEmpty());
        featureFlagRepository.save(flag);
        registrar(flag, null);
        return FeatureFlagResponse.from(flag);
    }

    @Transactional(readOnly = true)
    public List<FeatureFlagResponse> listar() {
        return featureFlagRepository.findAll().stream().map(FeatureFlagResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public FeatureFlagResponse buscar(String chave) { return FeatureFlagResponse.from(buscarEntidade(chave)); }

    @Transactional
    public FeatureFlagResponse atualizar(String chave, FeatureFlagRequest request) {
        FeatureFlag flag = buscarEntidade(chave);
        String antes = serializar(flag);
        if (!chave.equals(request.chave())) throw new ConflitoDeDadosException("A chave do corpo deve ser igual à chave da URL");
        flag.atualizar(request.ativa(), request.percentualRollout(), request.usuariosVipOrEmpty());
        historicoRepository.save(new HistoricoAlteracao(flag, antes, serializar(flag)));
        return FeatureFlagResponse.from(flag);
    }

    @Transactional
    public FeatureFlagResponse alterarAtivacao(String chave, AtivacaoRequest request) {
        FeatureFlag flag = buscarEntidade(chave);
        String antes = serializar(flag);
        flag.alterarAtivacao(request.ativa());
        registrar(flag, antes);
        return FeatureFlagResponse.from(flag);
    }

    @Transactional
    public void remover(String chave) {
        FeatureFlag flag = buscarEntidade(chave);
        featureFlagRepository.delete(flag);
    }

    @Transactional(readOnly = true)
    public AvaliacaoResponse avaliar(String chave, String usuarioId) {
        FeatureFlag flag = buscarEntidade(chave);
        AvaliadorFeatureFlag.Resultado resultado = avaliador.avaliar(flag, usuarioId);
        return new AvaliacaoResponse(chave, usuarioId, resultado.habilitada(), resultado.motivo(), resultado.bucket());
    }

    @Transactional(readOnly = true)
    public List<HistoricoAlteracaoResponse> historico(String chave) {
        FeatureFlag flag = buscarEntidade(chave);
        return historicoRepository.findByFeatureFlagOrderByCriadoEmDesc(flag).stream().map(HistoricoAlteracaoResponse::from).toList();
    }

    private FeatureFlag buscarEntidade(String chave) {
        return featureFlagRepository.findByChave(chave)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Feature flag não encontrada: " + chave));
    }

    private void registrar(FeatureFlag flag, String antes) { historicoRepository.save(new HistoricoAlteracao(flag, antes, serializar(flag))); }

    private String serializar(FeatureFlag flag) { return serializar(flag, flag.getChave()); }

    private String serializar(FeatureFlag flag, String chave) {
        try {
            return objectMapper.writeValueAsString(Map.of("chave", chave, "ativa", flag.isAtiva(), "percentualRollout", flag.getPercentualRollout(), "usuariosVip", flag.getUsuariosVip()));
        } catch (Exception exception) {
            throw new IllegalStateException("Não foi possível registrar o estado da feature flag", exception);
        }
    }
}
