package com.jlg.orchestration.client;

import java.time.Duration;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.Test;

class OutboundApiPropertiesTest {

	@Test
	void serviceOverridesDefaultsAndMergesHeaders() {
		OutboundApiProperties properties = new OutboundApiProperties();

		OutboundApiProperties.ServiceProperties defaults = new OutboundApiProperties.ServiceProperties();
		defaults.setConnectTimeout(Duration.ofSeconds(30));
		defaults.setReadTimeout(Duration.ofSeconds(30));
		defaults.setMaxRetries(2);
		defaults.setHeaders(Map.of("Content-Type", "application/json"));

		OutboundApiProperties.ServiceProperties service = new OutboundApiProperties.ServiceProperties();
		service.setPath("/cart/reprice");
		service.setConnectTimeout(Duration.ofSeconds(5));
		service.setHeaders(Map.of("X-Service", "price"));

		properties.getServices().put("defaults", defaults);
		properties.getServices().put("price", service);

		OutboundApiProperties.ServiceProperties resolved = properties.getService("price");

		assertEquals("/cart/reprice", resolved.getPath());
		assertEquals(Duration.ofSeconds(5), resolved.getConnectTimeout());
		assertEquals(Duration.ofSeconds(30), resolved.getReadTimeout());
		assertEquals(2, resolved.getMaxRetries());
		assertEquals("application/json", resolved.getHeaders().get("Content-Type"));
		assertEquals("price", resolved.getHeaders().get("X-Service"));
	}

	@Test
	void fallsBackToDefaultsWhenServiceFieldsAreNull() {
		OutboundApiProperties properties = new OutboundApiProperties();

		OutboundApiProperties.ServiceProperties defaults = new OutboundApiProperties.ServiceProperties();
		defaults.setConnectTimeout(Duration.ofSeconds(30));
		defaults.setReadTimeout(Duration.ofSeconds(60));
		defaults.setMaxRetries(3);

		OutboundApiProperties.ServiceProperties service = new OutboundApiProperties.ServiceProperties();
		service.setPath("/order/submit");

		properties.getServices().put("defaults", defaults);
		properties.getServices().put("order-submit", service);

		OutboundApiProperties.ServiceProperties resolved = properties.getService("order-submit");

		assertEquals("/order/submit", resolved.getPath());
		assertEquals(Duration.ofSeconds(30), resolved.getConnectTimeout());
		assertEquals(Duration.ofSeconds(60), resolved.getReadTimeout());
		assertEquals(3, resolved.getMaxRetries());
	}

	@Test
	void throwsWhenServiceNotConfigured() {
		OutboundApiProperties properties = new OutboundApiProperties();
		assertThrows(IllegalArgumentException.class, () -> properties.getService("unknown"));
	}

	@Test
	void authTypePropertiesAreAccessibleByName() {
		OutboundApiProperties properties = new OutboundApiProperties();

		OutboundApiProperties.AuthTypeProperties oleAuth = new OutboundApiProperties.AuthTypeProperties();
		oleAuth.setUsername("ole-user");
		oleAuth.setPassword("secret");
		properties.getAuthTypes().put("ole", oleAuth);

		OutboundApiProperties.AuthTypeProperties resolved = properties.getAuthTypes().get("ole");

		assertEquals("ole-user", resolved.getUsername());
		assertEquals("secret", resolved.getPassword());
	}

	@Test
	void mergeWithNullDefaultHeaders_treatsAsEmpty() {
		OutboundApiProperties properties = new OutboundApiProperties();

		OutboundApiProperties.ServiceProperties defaults = new OutboundApiProperties.ServiceProperties();
		defaults.setHeaders(null);

		OutboundApiProperties.ServiceProperties service = new OutboundApiProperties.ServiceProperties();
		service.setPath("/api");
		service.setHeaders(Map.of("X-Custom", "value"));

		properties.getServices().put("defaults", defaults);
		properties.getServices().put("svc", service);

		OutboundApiProperties.ServiceProperties resolved = properties.getService("svc");

		assertEquals("value", resolved.getHeaders().get("X-Custom"));
	}

	@Test
	void headersToPropagateUnionDefaultsAndServiceLists() {
		OutboundApiProperties properties = new OutboundApiProperties();

		OutboundApiProperties.ServiceProperties defaults = new OutboundApiProperties.ServiceProperties();
		defaults.setHeadersToPropagate(List.of("X-Customer-Number"));

		OutboundApiProperties.ServiceProperties service = new OutboundApiProperties.ServiceProperties();
		service.setPath("/api");
		service.setHeadersToPropagate(List.of("X-Tenant-Id"));

		properties.getServices().put("defaults", defaults);
		properties.getServices().put("svc", service);

		List<String> resolved = properties.getService("svc").getHeadersToPropagate();

		assertEquals(List.of("X-Customer-Number", "X-Tenant-Id"), resolved);
	}

	@Test
	void headersToPropagateInheritsDefaultsWhenServiceListIsEmpty() {
		OutboundApiProperties properties = new OutboundApiProperties();

		OutboundApiProperties.ServiceProperties defaults = new OutboundApiProperties.ServiceProperties();
		defaults.setHeadersToPropagate(List.of("X-Customer-Number"));

		OutboundApiProperties.ServiceProperties service = new OutboundApiProperties.ServiceProperties();
		service.setPath("/api");

		properties.getServices().put("defaults", defaults);
		properties.getServices().put("svc", service);

		assertEquals(List.of("X-Customer-Number"), properties.getService("svc").getHeadersToPropagate());
	}

	@Test
	void headersToPropagateDeduplicatesAcrossDefaultsAndService() {
		OutboundApiProperties properties = new OutboundApiProperties();

		OutboundApiProperties.ServiceProperties defaults = new OutboundApiProperties.ServiceProperties();
		defaults.setHeadersToPropagate(List.of("X-Customer-Number"));

		OutboundApiProperties.ServiceProperties service = new OutboundApiProperties.ServiceProperties();
		service.setPath("/api");
		service.setHeadersToPropagate(List.of("X-Customer-Number", "X-Tenant-Id"));

		properties.getServices().put("defaults", defaults);
		properties.getServices().put("svc", service);

		assertEquals(List.of("X-Customer-Number", "X-Tenant-Id"), properties.getService("svc").getHeadersToPropagate());
	}

	@Test
	void retryEnabled_defaultsToTrueWhenNullEverywhere() {
		OutboundApiProperties properties = new OutboundApiProperties();
		properties.getServices().put("defaults", new OutboundApiProperties.ServiceProperties());
		OutboundApiProperties.ServiceProperties service = new OutboundApiProperties.ServiceProperties();
		service.setPath("/api");
		properties.getServices().put("svc", service);

		assertTrue(properties.getService("svc").isRetryEnabled());
	}

	@Test
	void retryEnabled_serviceExplicitFalseOverridesDefaultTrue() {
		OutboundApiProperties properties = new OutboundApiProperties();
		OutboundApiProperties.ServiceProperties defaults = new OutboundApiProperties.ServiceProperties();
		defaults.setRetryEnabled(true);
		OutboundApiProperties.ServiceProperties service = new OutboundApiProperties.ServiceProperties();
		service.setPath("/api");
		service.setRetryEnabled(false);
		properties.getServices().put("defaults", defaults);
		properties.getServices().put("svc", service);

		assertFalse(properties.getService("svc").isRetryEnabled());
	}

	@Test
	void retryEnabled_inheritsFromDefaultsWhenServiceDoesNotSet() {
		OutboundApiProperties properties = new OutboundApiProperties();
		OutboundApiProperties.ServiceProperties defaults = new OutboundApiProperties.ServiceProperties();
		defaults.setRetryEnabled(false);
		OutboundApiProperties.ServiceProperties service = new OutboundApiProperties.ServiceProperties();
		service.setPath("/api");
		properties.getServices().put("defaults", defaults);
		properties.getServices().put("svc", service);

		assertFalse(properties.getService("svc").isRetryEnabled());
	}
}
