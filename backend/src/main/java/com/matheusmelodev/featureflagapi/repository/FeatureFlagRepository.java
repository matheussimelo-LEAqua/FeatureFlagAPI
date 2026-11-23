package com.matheusmelodev.featureflagapi.repository;

import com.matheusmelodev.featureflagapi.domain.entity.FeatureFlag;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface FeatureFlagRepository extends JpaRepository<FeatureFlag, UUID> {
    Optional<FeatureFlag> findByChave(String chave);
    boolean existsByChave(String chave);
}
