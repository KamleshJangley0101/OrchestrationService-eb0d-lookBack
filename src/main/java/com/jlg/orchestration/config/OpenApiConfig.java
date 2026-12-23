package com.jlg.orchestration.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Configures the OpenAPI / Swagger UI metadata for this microservice.
 * The UI is available at {@code /swagger-ui.html} and the raw spec at
 * {@code /api-docs} when the application is running.
 */
@Configuration
public class OpenApiConfig {

	@Bean
	public OpenAPI openAPI() {
		return new OpenAPI()
				.info(new Info()
						.title("OLE Orchestrator API")
						.description("Receives requests from clients, validates and remaps them, calls OLE, and returns the remapped response.")
						.version("1.0.0"));
	}
}
