package com.matheusmelodev.featureflagapi.service.calculos;

import com.matheusmelodev.featureflagapi.domain.entity.FeatureFlag;
import com.matheusmelodev.featureflagapi.domain.enums.MotivoAvaliacao;

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

public final class AvaliadorFeatureFlag {
    public Resultado avaliar(FeatureFlag flag, String usuarioId) {
        if (!flag.isAtiva())
            return new Resultado(false, MotivoAvaliacao.FLAG_DESATIVADA, null);
        if (flag.getUsuariosVip().contains(usuarioId))
            return new Resultado(true, MotivoAvaliacao.USUARIO_VIP, null);
        if (flag.getPercentualRollout() == 0)
            return new Resultado(false, MotivoAvaliacao.ROLLOUT_ZERO, null);
        if (flag.getPercentualRollout() == 100)
            return new Resultado(true, MotivoAvaliacao.ROLLOUT_TOTAL, null);

        int bucket = bucket(flag.getChave() + ":" + usuarioId);
        boolean habilitada = bucket < flag.getPercentualRollout();
        return new Resultado(habilitada,
                habilitada ? MotivoAvaliacao.ROLLOUT_PERCENTUAL : MotivoAvaliacao.FORA_DO_ROLLOUT,
                bucket);
    }

    private int bucket(String valor) {
        try {
            byte[] hash = MessageDigest.getInstance("SHA-256").digest(valor.getBytes(StandardCharsets.UTF_8));
            return Math.floorMod(ByteBuffer.wrap(hash).getInt(), 100);
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 indisponível", exception);
        }
    }

    public record Resultado(boolean habilitada, MotivoAvaliacao motivo, Integer bucket) { }
}
