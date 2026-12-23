package com.jlg.orchestration.filter;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class InboundApiPropertiesTest {

	private InboundApiProperties properties;

	@BeforeEach
	void setUp() {
		properties = new InboundApiProperties();

		InboundApiProperties.LoggingProperties defaults = new InboundApiProperties.LoggingProperties();
		defaults.setLogRequest(true);
		defaults.setLogResponse(true);
		defaults.setLogReqPayload(true);
		defaults.setLogResPayload(true);
		properties.getServices().put("defaults", defaults);

		InboundApiProperties.LoggingProperties status = new InboundApiProperties.LoggingProperties();
		status.setPath("/orchestration/api/status");
		status.setLogRequest(false);
		status.setLogResponse(false);
		status.setLogReqPayload(false);
		status.setLogResPayload(false);
		properties.getServices().put("status", status);
	}

	@Test
	void suppressesAllLoggingForStatusEndpoint() {
		InboundApiProperties.LoggingProperties resolved =
				properties.resolve("/orchestration/api/status", "GET");

		assertThat(resolved.isLogRequest()).isFalse();
		assertThat(resolved.isLogResponse()).isFalse();
		assertThat(resolved.isLogReqPayload()).isFalse();
		assertThat(resolved.isLogResPayload()).isFalse();
	}

	@Test
	void keepsDefaultLoggingForOtherEndpoints() {
		InboundApiProperties.LoggingProperties resolved =
				properties.resolve("/orchestration/api/v1/shipping/shipping-options", "POST");

		assertThat(resolved.isLogRequest()).isTrue();
		assertThat(resolved.isLogResponse()).isTrue();
	}
}

