package com.matheusmelodev.featureflagapi.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;

public record ErroResponse(
        @Schema(description = "Status HTTP", example = "404")
        int status,
        @Schema(description = "Mensagem do erro", example = "Feature flag não encontrada")
        String mensagem,
        @Schema(description = "Momento do erro", example = "2026-11-22T12:00:00Z")
        Instant timestamp
) { }
