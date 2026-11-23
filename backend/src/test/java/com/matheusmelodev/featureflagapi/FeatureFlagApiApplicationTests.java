package com.matheusmelodev.featureflagapi;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;

class FeatureFlagApiApplicationTests {

	@Test
	void deveDisponibilizarClassePrincipal() {
		Assertions.assertNotNull(FeatureFlagApiApplication.class);
	}

}
