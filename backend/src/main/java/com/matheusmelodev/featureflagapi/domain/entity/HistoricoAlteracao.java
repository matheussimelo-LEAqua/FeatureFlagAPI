package com.matheusmelodev.featureflagapi.domain.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.UUID;

//Registro de auditoria - imutável - append-only

@Entity
@Table(name = "historico_alteracoes")
@Getter
@NoArgsConstructor
public class HistoricoAlteracao {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "feature_flag_id", nullable = false)
    private FeatureFlag featureFlag;

    @Column(name = "estado_antes", columnDefinition = "text") //ignora o VARCHAR(255)
    private String estadoAntes;

    @Column(name = "estado_depois", nullable = false, columnDefinition = "text") //ignora o VARCHAR(255)
    private String estadoDepois;

    @Column(nullable = false, updatable = false)
    private Instant criadoEm;

    public HistoricoAlteracao(FeatureFlag featureFlag, String estadoAntes, String estadoDepois) {
        this.featureFlag = featureFlag;
        this.estadoAntes = estadoAntes;
        this.estadoDepois = estadoDepois;
        this.criadoEm = Instant.now();
    }
}
