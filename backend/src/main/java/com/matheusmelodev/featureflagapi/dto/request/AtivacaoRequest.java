package com.matheusmelodev.featureflagapi.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

public record AtivacaoRequest(
        @Schema(description = "Novo estado de ativação da flag", example = "false")
        @NotNull
        Boolean ativa
) { }
