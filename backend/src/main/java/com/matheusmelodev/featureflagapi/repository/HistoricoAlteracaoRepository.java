package com.matheusmelodev.featureflagapi.repository;

import com.matheusmelodev.featureflagapi.domain.entity.HistoricoAlteracao;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;
import java.util.List;
import com.matheusmelodev.featureflagapi.domain.entity.FeatureFlag;

public interface HistoricoAlteracaoRepository extends JpaRepository<HistoricoAlteracao, UUID> {
    List<HistoricoAlteracao> findByFeatureFlagOrderByCriadoEmDesc(FeatureFlag featureFlag);
}
