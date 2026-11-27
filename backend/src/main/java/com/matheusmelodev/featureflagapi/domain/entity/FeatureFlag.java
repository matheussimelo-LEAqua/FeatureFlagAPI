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
    //Cria uma tabela auxiliar para guardar os valores (string) ligados á flag.
    @ElementCollection(fetch = FetchType.EAGER) //Trade-off de LAZY
    @CollectionTable(name = "feature_flag_usuarios_vip", joinColumns = @JoinColumn(name = "feature_flag_id"))
    @Column(name = "usuario_id", nullable = false, length = 150)
    private Set<String> usuariosVip = new HashSet<>(); //Set<> trade-off de list. Ele impede duplicatas automaticamente.

    @Column(nullable = true ,length = 150)
    private String descricao;

    public FeatureFlag(String chave, boolean ativa, int percentualRollout, Set<String> usuariosVip, String descricao) {
        this.chave = chave;
        this.ativa = ativa;
        this.percentualRollout = percentualRollout;
        this.usuariosVip = ajustarUsuarioVip(usuariosVip);
        this.descricao = normalizarDescricao(descricao);
    }

    public void atualizar(boolean ativa, int percentualRollout, Set<String> usuariosVip, String descricao) {
        this.ativa = ativa;
        this.percentualRollout = percentualRollout;
        this.usuariosVip = ajustarUsuarioVip(usuariosVip);
        this.descricao = normalizarDescricao(descricao);
    }

    public void alterarAtivacao(boolean ativa) {
        this.ativa = ativa;
    }

    //Apenas para reutilização

    private String normalizarDescricao(String descricao){
        return  (descricao == null || descricao.isBlank()) ? null : descricao.trim();
    }

    private Set<String> ajustarUsuarioVip(Set<String> usuariosVip){
        return usuariosVip == null ? new HashSet<>() : new HashSet<>(usuariosVip);
    }
}
