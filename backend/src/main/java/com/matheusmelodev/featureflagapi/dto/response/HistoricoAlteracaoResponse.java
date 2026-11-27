package com.matheusmelodev.featureflagapi.dto.response;

import com.matheusmelodev.featureflagapi.domain.entity.HistoricoAlteracao;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;
import java.util.UUID;

public record HistoricoAlteracaoResponse(
        @Schema(description = "Identificador do registro de auditoria", example = "550e8400-e29b-41d4-a716-446655440000")
        UUID id,
        @Schema(description = "Estado anterior em JSON; nulo na criação", example = "{\"ativa\":false}")
        String estadoAntes,
        @Schema(description = "Estado posterior em JSON", example = "{\"ativa\":true}")
        String estadoDepois,
        @Schema(description = "Data e hora da alteração", example = "2026-11-22T12:00:00Z")
        Instant criadoEm
) {
    public static HistoricoAlteracaoResponse from(HistoricoAlteracao historico) {
        return new HistoricoAlteracaoResponse(
                historico.getId(),
                historico.getEstadoAntes(),
                historico.getEstadoDepois(),
                historico.getCriadoEm());
    }
}
