package com.matheusmelodev.featureflagapi.dto.response;

import com.matheusmelodev.featureflagapi.domain.entity.FeatureFlag;
import io.swagger.v3.oas.annotations.media.Schema;

import java.util.Set;
import java.util.UUID;

public record FeatureFlagResponse(
        @Schema(description = "Identificador técnico", example = "550e8400-e29b-41d4-a716-446655440000")
        UUID id,
        @Schema(description = "Chave única da feature flag", example = "novo-checkout")
        String chave,
        @Schema(description = "Estado atual da flag", example = "true")
        boolean ativa,
        @Schema(description = "Percentual de rollout", example = "25")
        int percentualRollout,
        @Schema(description = "Usuários com acesso VIP", example = "[\"usuario-123\"]")
        Set<String> usuariosVip,
        @Schema(description = "Descrição da flag", example = "Modo escuro da interface")
        String descricao
) {
    public static FeatureFlagResponse from(FeatureFlag flag) {
        return new FeatureFlagResponse(
                flag.getId(),
                flag.getChave(),
                flag.isAtiva(),
                flag.getPercentualRollout(),
                Set.copyOf(flag.getUsuariosVip()),
                flag.getDescricao());
    }
}
/**
 * O uso de métodos nos DTO's são para simplificar o service a partir do momento que esse DTO é chamado várias vezes.
 * set.copyof segue basicamente a ideia de transformar aquel atributo num pdf, ou seja, imutável apenas para leitura.
 */