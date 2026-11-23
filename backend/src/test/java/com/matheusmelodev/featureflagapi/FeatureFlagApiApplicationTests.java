package com.matheusmelodev.featureflagapi;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class FeatureFlagApiApplicationTests {

    @Test
    @DisplayName("Deve disponibilizar a classe principal da aplicação")
    void deveDisponibilizarClassePrincipal() {
        // ARRANGE
        Class<FeatureFlagApiApplication> classePrincipal;

        // ACT
        classePrincipal = FeatureFlagApiApplication.class;

        // ASSERT
        Assertions.assertNotNull(classePrincipal);
    }

}
