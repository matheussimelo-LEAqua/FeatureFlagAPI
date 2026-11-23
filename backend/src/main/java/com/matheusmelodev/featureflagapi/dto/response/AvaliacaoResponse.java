package com.matheusmelodev.featureflagapi.dto.response;

import com.matheusmelodev.featureflagapi.domain.enums.MotivoAvaliacao;
import io.swagger.v3.oas.annotations.media.Schema;

public record AvaliacaoResponse(
        @Schema(description = "Chave avaliada", example = "novo-checkout")
        String chave,
        @Schema(description = "Usuário avaliado", example = "usuario-123")
        String usuarioId,
        @Schema(description = "Resultado da avaliação", example = "true")
        boolean habilitada,
        @Schema(description = "Motivo da decisão", example = "USUARIO_VIP")
        MotivoAvaliacao motivo,
        @Schema(description = "Bucket determinístico; nulo quando não depende do rollout", example = "42")
        Integer bucket
) { }
