package com.matheusmelodev.featureflagapi.repository;

import com.matheusmelodev.featureflagapi.domain.entity.FeatureFlag;
import com.matheusmelodev.featureflagapi.domain.entity.HistoricoAlteracao;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface HistoricoAlteracaoRepository extends JpaRepository<HistoricoAlteracao, UUID> {
    List<HistoricoAlteracao> findByFeatureFlagOrderByCriadoEmDesc(FeatureFlag featureFlag);

    void deleteByFeatureFlag(FeatureFlag featureFlag);
}
