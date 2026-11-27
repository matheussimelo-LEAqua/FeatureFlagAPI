package com.matheusmelodev.featureflagapi.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.Collections;
import java.util.Set;

public record FeatureFlagRequest(
        @Schema(description = "Chave única da feature flag", example = "novo-checkout")
        @NotBlank
        @Size(max = 100)
        @Pattern(regexp = "^[a-z0-9-]+$", message = "deve conter apenas letras minúsculas, números e hífens")
        String chave,

        @Schema(description = "Indica se a flag está habilitada", example = "true")
        @NotNull
        Boolean ativa,

        @Schema(description = "Percentual de rollout entre 0 e 100", example = "25")
        @NotNull
        @Min(0)
        @Max(100)
        Integer percentualRollout,

        @Schema(description = "Identificadores dos usuários com acesso VIP", example = "[\"usuario-123\", \"usuario-456\"]")
        Set<@NotBlank @Size(max = 150) String> usuariosVip,

        @Schema(description = "Descrição da flag", example = "Flag para modo escuro da interface")
        @Size(max = 150)
        String descricao
) {
    public Set<String> usuariosVipOrEmpty() {
        return usuariosVip == null ? Collections.emptySet() : usuariosVip;
        //Trade-off Collections.empytSet gasta 0 memória, já existe na JVM. new HashSet aloca um objt novo na RAM.
        //Também é imutável, o dado entra sem poder de .add(), .remove e só quando recebe o atualizar() na entity o hibernate gerencia.
    }
}
