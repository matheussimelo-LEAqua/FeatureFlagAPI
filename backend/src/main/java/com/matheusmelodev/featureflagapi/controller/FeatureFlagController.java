package com.matheusmelodev.featureflagapi.controller;

import com.matheusmelodev.featureflagapi.dto.request.AtivacaoRequest;
import com.matheusmelodev.featureflagapi.dto.request.FeatureFlagRequest;
import com.matheusmelodev.featureflagapi.dto.response.AvaliacaoResponse;
import com.matheusmelodev.featureflagapi.dto.response.FeatureFlagResponse;
import com.matheusmelodev.featureflagapi.dto.response.HistoricoAlteracaoResponse;
import com.matheusmelodev.featureflagapi.service.FeatureFlagService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.enums.ParameterIn;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/feature-flags")
@RequiredArgsConstructor
@Tag(name = "Feature Flags", description = "Gerenciamento e avaliação de feature flags")
public class FeatureFlagController {
    private final FeatureFlagService service;

    @PostMapping
    @Operation(summary = "Cria uma feature flag")
    @ApiResponses({@ApiResponse(responseCode = "201", description = "Flag criada"), @ApiResponse(responseCode = "400", description = "Dados inválidos"), @ApiResponse(responseCode = "409", description = "Chave já existente")})
    public ResponseEntity<FeatureFlagResponse> criar(@Valid @RequestBody FeatureFlagRequest request) {
        FeatureFlagResponse response = service.criar(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest().path("/{chave}").buildAndExpand(response.chave()).toUri();
        return ResponseEntity.created(location).body(response);
    }

    @GetMapping
    @Operation(summary = "Lista todas as feature flags")
    @ApiResponse(responseCode = "200", description = "Lista retornada")
    public ResponseEntity<List<FeatureFlagResponse>> listar() { return ResponseEntity.ok(service.listar()); }

    @GetMapping("/{chave}")
    @Operation(summary = "Busca uma feature flag pela chave")
    @ApiResponses({@ApiResponse(responseCode = "200", description = "Flag encontrada"), @ApiResponse(responseCode = "404", description = "Flag não encontrada")})
    public ResponseEntity<FeatureFlagResponse> buscar(@PathVariable String chave) { return ResponseEntity.ok(service.buscar(chave)); }

    @PutMapping("/{chave}")
    @Operation(summary = "Atualiza uma feature flag")
    @ApiResponses({@ApiResponse(responseCode = "200", description = "Flag atualizada"), @ApiResponse(responseCode = "400", description = "Dados inválidos"), @ApiResponse(responseCode = "404", description = "Flag não encontrada"), @ApiResponse(responseCode = "409", description = "Chave incompatível")})
    public ResponseEntity<FeatureFlagResponse> atualizar(@PathVariable String chave, @Valid @RequestBody FeatureFlagRequest request) { return ResponseEntity.ok(service.atualizar(chave, request)); }

    @PatchMapping("/{chave}/ativacao")
    @Operation(summary = "Liga ou desliga uma feature flag")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Estado alterado"),
            @ApiResponse(responseCode = "400", description = "Dados inválidos"),
            @ApiResponse(responseCode = "404", description = "Flag não encontrada")})
    public ResponseEntity<FeatureFlagResponse> alterarAtivacao(@PathVariable String chave, @Valid @RequestBody AtivacaoRequest request) {
        return ResponseEntity.ok(service.alterarAtivacao(chave, request)); }

    @DeleteMapping("/{chave}")
    @Operation(summary = "Remove uma feature flag")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Flag removida"),
            @ApiResponse(responseCode = "404", description = "Flag não encontrada")})
    public ResponseEntity<Void> remover(@PathVariable String chave) { service.remover(chave); return ResponseEntity.noContent().build(); }

    @GetMapping("/{chave}/avaliacoes")
    @Operation(summary = "Avalia o acesso de um usuário a uma flag")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Avaliação realizada"),
            @ApiResponse(responseCode = "400", description = "Usuário não informado"),
            @ApiResponse(responseCode = "404", description = "Flag não encontrada")})
    public ResponseEntity<AvaliacaoResponse> avaliar(@PathVariable String chave,
            @Parameter(description = "Identificador do usuário", required = true, in = ParameterIn.QUERY, example = "usuario-123")
            @RequestParam String usuarioId) {
        return ResponseEntity.ok(service.avaliar(chave, usuarioId));
    }

    @GetMapping("/{chave}/historico")
    @Operation(summary = "Consulta o histórico de alterações de uma flag")
    @ApiResponses({@ApiResponse(responseCode = "200", description = "Histórico retornado"), @ApiResponse(responseCode = "404", description = "Flag não encontrada")})
    public ResponseEntity<List<HistoricoAlteracaoResponse>> historico(@PathVariable String chave) {
        return ResponseEntity.ok(service.historico(chave));
    }
}
