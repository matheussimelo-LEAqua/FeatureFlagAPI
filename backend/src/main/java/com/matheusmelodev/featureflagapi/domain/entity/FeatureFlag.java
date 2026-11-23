package com.matheusmelodev.featureflagapi.domain.entity;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

@Entity
@Table(name = "feature_flags", uniqueConstraints = @UniqueConstraint(name = "uk_feature_flags_chave", columnNames = "chave"))
@Getter
@NoArgsConstructor
public class FeatureFlag {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false, length = 100)
    private String chave;

    @Column(nullable = false)
    private boolean ativa;

    @Column(nullable = false)
    private int percentualRollout;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "feature_flag_usuarios_vip", joinColumns = @JoinColumn(name = "feature_flag_id"))
    @Column(name = "usuario_id", nullable = false, length = 150)
    private Set<String> usuariosVip = new HashSet<>();

    public FeatureFlag(String chave, boolean ativa, int percentualRollout, Set<String> usuariosVip) {
        this.chave = chave;
        this.ativa = ativa;
        this.percentualRollout = percentualRollout;
        this.usuariosVip = usuariosVip == null ? new HashSet<>() : new HashSet<>(usuariosVip);
    }

    public void atualizar(boolean ativa, int percentualRollout, Set<String> usuariosVip) {
        this.ativa = ativa;
        this.percentualRollout = percentualRollout;
        this.usuariosVip = usuariosVip == null ? new HashSet<>() : new HashSet<>(usuariosVip);
    }

    public void alterarAtivacao(boolean ativa) {
        this.ativa = ativa;
    }
}
