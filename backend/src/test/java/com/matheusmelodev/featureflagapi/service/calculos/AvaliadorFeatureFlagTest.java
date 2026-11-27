package com.matheusmelodev.featureflagapi.service.calculos;

import com.matheusmelodev.featureflagapi.domain.entity.FeatureFlag;
import com.matheusmelodev.featureflagapi.domain.enums.MotivoAvaliacao;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AvaliadorFeatureFlagTest {

    private final AvaliadorFeatureFlag avaliador = new AvaliadorFeatureFlag();

    @Test
    @DisplayName("Deve negar acesso imediatamente quando a flag está desativada")
    void deveNegarQuandoFlagDesativada() {
        // ARRANGE
        FeatureFlag flag = new FeatureFlag("novo-checkout", false, 100, Set.of("usuario-vip"), "Descrição da flag");

        // ACT
        AvaliadorFeatureFlag.Resultado resultado = avaliador.avaliar(flag, "usuario-vip");

        // ASSERT
        assertFalse(resultado.habilitada());
        assertEquals(MotivoAvaliacao.FLAG_DESATIVADA, resultado.motivo());
        assertNull(resultado.bucket());
    }

    @Test
    @DisplayName("Deve liberar usuário VIP antes de avaliar o rollout")
    void deveLiberarUsuarioVip() {
        // ARRANGE
        FeatureFlag flag = new FeatureFlag("novo-checkout", true, 0, Set.of("usuario-vip"), "Descrição da flag");

        // ACT
        AvaliadorFeatureFlag.Resultado resultado = avaliador.avaliar(flag, "usuario-vip");

        // ASSERT
        assertTrue(resultado.habilitada());
        assertEquals(MotivoAvaliacao.USUARIO_VIP, resultado.motivo());
        assertNull(resultado.bucket());
    }

    @Test
    @DisplayName("Deve negar rollout percentual zero")
    void deveNegarRolloutZero() {
        // ARRANGE
        FeatureFlag flag = new FeatureFlag("novo-checkout", true, 0, Set.of(), "Descrição da flag");

        // ACT
        AvaliadorFeatureFlag.Resultado resultado = avaliador.avaliar(flag, "usuario-1");

        // ASSERT
        assertFalse(resultado.habilitada());
        assertEquals(MotivoAvaliacao.ROLLOUT_ZERO, resultado.motivo());
        assertNull(resultado.bucket());
    }

    @Test
    @DisplayName("Deve liberar rollout total")
    void deveLiberarRolloutTotal() {
        // ARRANGE
        FeatureFlag flag = new FeatureFlag("novo-checkout", true, 100, Set.of(), "Descrição da flag");

        // ACT
        AvaliadorFeatureFlag.Resultado resultado = avaliador.avaliar(flag, "usuario-1");

        // ASSERT
        assertTrue(resultado.habilitada());
        assertEquals(MotivoAvaliacao.ROLLOUT_TOTAL, resultado.motivo());
        assertNull(resultado.bucket());
    }

    @Test
    @DisplayName("Deve avaliar deterministicamente os caminhos dentro e fora do rollout")
    void deveAvaliarRolloutPercentualComDeterminismo() {
        // ARRANGE
        FeatureFlag flag = new FeatureFlag("novo-checkout", true, 50, Set.of(), "Descrição da flag");

        // ACT
        AvaliadorFeatureFlag.Resultado dentro = avaliador.avaliar(flag, "bob");
        AvaliadorFeatureFlag.Resultado fora = avaliador.avaliar(flag, "user-1");
        AvaliadorFeatureFlag.Resultado repetido = avaliador.avaliar(flag, "bob");

        // ASSERT
        assertTrue(dentro.habilitada());
        assertEquals(MotivoAvaliacao.ROLLOUT_PERCENTUAL, dentro.motivo());
        assertEquals(4, dentro.bucket());
        assertFalse(fora.habilitada());
        assertEquals(MotivoAvaliacao.FORA_DO_ROLLOUT, fora.motivo());
        assertEquals(94, fora.bucket());
        assertNotNull(repetido.bucket());
        assertEquals(dentro, repetido);
    }
}
