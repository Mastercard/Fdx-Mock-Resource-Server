package com.mastercard.fdx.mock.config;

import io.swagger.v3.oas.models.OpenAPI;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

class SwaggerConfigTest {

	@Test
	void springOpenAPI_declaresApacheLicense() {
		OpenAPI api = new SwaggerConfig().springOpenAPI();
		assertNotNull(api.getInfo());
		assertEquals("Apache 2.0", api.getInfo().getLicense().getName());
		assertEquals("https://www.apache.org/licenses/LICENSE-2.0", api.getInfo().getLicense().getUrl());
	}
}
