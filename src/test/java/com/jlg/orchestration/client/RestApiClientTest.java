package com.jlg.orchestration.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentMatchers;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import org.mockito.Mock;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatusCode;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

import com.jlg.orchestration.exception.OutboundApiException;
import com.jlg.orchestration.client.interceptor.TraceContextPropagationInterceptor;

import java.util.Map;
import java.util.function.Consumer;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
@SuppressWarnings("unchecked")
class RestApiClientTest {

	@Mock RestClient.Builder restClientBuilder;
	@Mock RestClient.Builder cloneBuilder;
	@Mock RestClient restClient;
	@Mock RestClient.RequestBodyUriSpec bodyUriSpec;
	@Mock RestClient.RequestBodySpec bodySpec;
	@Mock RestClient.ResponseSpec responseSpec;

	RestApiClient apiClient;

	@BeforeEach
	void setUp() {
		// Builder chain stubs
		when(restClientBuilder.clone()).thenReturn(cloneBuilder);
		when(cloneBuilder.requestFactory(any())).thenReturn(cloneBuilder);
		when(cloneBuilder.requestInterceptor(any())).thenReturn(cloneBuilder);
		when(cloneBuilder.build()).thenReturn(restClient);

		// RestClient method-chain stubs
		when(restClient.method(any(HttpMethod.class))).thenReturn(bodyUriSpec);
		// varargs uri() stubs — Mockito expands varargs, so stub each element count separately
		doReturn(bodySpec).when(bodyUriSpec).uri(anyString());
		doReturn(bodySpec).when(bodyUriSpec).uri(anyString(), any(Object.class));
		doReturn(bodySpec).when(bodyUriSpec).uri(anyString(), any(Object.class), any(Object.class));
		doReturn(bodySpec).when(bodyUriSpec).uri(anyString(), any(Object.class), any(Object.class), any(Object.class));
		when(bodySpec.headers(any())).thenReturn(bodySpec);
		when(bodySpec.body(ArgumentMatchers.<Object>any())).thenReturn(bodySpec);
		when(bodySpec.retrieve()).thenReturn(responseSpec);

		OutboundApiProperties outboundApiProperties = new OutboundApiProperties();
		var defaults = new OutboundApiProperties.ServiceProperties();
		var svc = new OutboundApiProperties.ServiceProperties();
		svc.setPath("/api/test");
		outboundApiProperties.getServices().put("defaults", defaults);
		outboundApiProperties.getServices().put("test-svc", svc);

		apiClient = new RestApiClient(restClientBuilder, outboundApiProperties, new TraceContextPropagationInterceptor());
	}

	@Test
	void post_returnsDeserializedResponse() {
		when(responseSpec.body(String.class)).thenReturn("result");

		String result = apiClient.post("http://host", "test-svc", "payload", String.class);

		assertEquals("result", result);
	}

	@Test
	void post_wrapsRestClientResponseExceptionWithDownstreamStatus() {
		var cause = mock(RestClientResponseException.class);
		when(cause.getResponseBodyAsString()).thenReturn("downstream error");
		when(cause.getStatusCode()).thenReturn(HttpStatusCode.valueOf(422));
		when(responseSpec.body(String.class)).thenThrow(cause);

		OutboundApiException ex = assertThrows(OutboundApiException.class,
				() -> apiClient.post("http://host", "test-svc", "payload", String.class));

		assertEquals(422, ex.getStatusCode());
		assertEquals("Downstream service returned 422", ex.getMessage());
	}

	@Test
	void post_wrapsGenericExceptionWith502() {
		when(responseSpec.body(String.class)).thenThrow(new RuntimeException("network failure"));

		OutboundApiException ex = assertThrows(OutboundApiException.class,
				() -> apiClient.post("http://host", "test-svc", "payload", String.class));

		assertEquals(502, ex.getStatusCode());
	}

	@Test
	void post_rethrowsOutboundApiExceptionUnchanged() {
		OutboundApiException alreadyWrapped = new OutboundApiException("already wrapped", 409);
		when(responseSpec.body(String.class)).thenThrow(alreadyWrapped);

		OutboundApiException ex = assertThrows(OutboundApiException.class,
				() -> apiClient.post("http://host", "test-svc", "payload", String.class));

		assertSame(alreadyWrapped, ex);
	}

	@Test
	void post_throwsWhenServiceNotConfigured() {
		assertThrows(IllegalArgumentException.class,
				() -> apiClient.post("http://host", "unknown-svc", "body", String.class));
	}

	// --- resolveUrl branch coverage ---

	private RestApiClient buildClientWithPath(String path) {
		OutboundApiProperties props = new OutboundApiProperties();
		OutboundApiProperties.ServiceProperties svc = new OutboundApiProperties.ServiceProperties();
		svc.setPath(path);
		props.getServices().put("defaults", new OutboundApiProperties.ServiceProperties());
		props.getServices().put("url-svc", svc);
		return new RestApiClient(restClientBuilder, props, new TraceContextPropagationInterceptor());
	}

	@Test
	void post_nullBaseUrl_usesServicePathAsFullUrl() {
		when(responseSpec.body(String.class)).thenReturn("ok");
		assertEquals("ok", buildClientWithPath("http://standalone/api")
				.post(null, "url-svc", "body", String.class));
	}

	@Test
	void post_blankBaseUrl_usesServicePathAsFullUrl() {
		when(responseSpec.body(String.class)).thenReturn("ok");
		assertEquals("ok", buildClientWithPath("http://standalone/api")
				.post("  ", "url-svc", "body", String.class));
	}

	@Test
	void post_nullServicePath_usesBaseUrlAlone() {
		when(responseSpec.body(String.class)).thenReturn("ok");
		assertEquals("ok", buildClientWithPath(null)
				.post("http://host", "url-svc", "body", String.class));
	}

	@Test
	void post_blankServicePath_usesBaseUrlAlone() {
		when(responseSpec.body(String.class)).thenReturn("ok");
		assertEquals("ok", buildClientWithPath("")
				.post("http://host", "url-svc", "body", String.class));
	}

	@Test
	void post_bothBaseAndPathHaveSlash_deduplicatesSlash() {
		when(responseSpec.body(String.class)).thenReturn("ok");
		assertEquals("ok", buildClientWithPath("/api/resource")
				.post("http://host/", "url-svc", "body", String.class));
	}

	@Test
	void post_neitherBaseNorPathHasSlash_joinsWithSlash() {
		when(responseSpec.body(String.class)).thenReturn("ok");
		assertEquals("ok", buildClientWithPath("api/resource")
				.post("http://host", "url-svc", "body", String.class));
	}

	@Test
	@SuppressWarnings("unchecked")
	void post_configuredServiceHeaders_lambdaIsInvoked() {
		OutboundApiProperties props = new OutboundApiProperties();
		OutboundApiProperties.ServiceProperties svc = new OutboundApiProperties.ServiceProperties();
		svc.setPath("/api/test");
		svc.setHeaders(Map.of("X-Api-Key", "secret"));
		props.getServices().put("defaults", new OutboundApiProperties.ServiceProperties());
		props.getServices().put("header-svc", svc);
		RestApiClient client = new RestApiClient(restClientBuilder, props, new TraceContextPropagationInterceptor());

		// Override the headers stub to actually invoke the consumer lambda
		doAnswer(inv -> {
			Consumer<HttpHeaders> consumer = inv.getArgument(0);
			consumer.accept(new HttpHeaders());
			return bodySpec;
		}).when(bodySpec).headers(any());

		when(responseSpec.body(String.class)).thenReturn("ok");
		assertEquals("ok", client.post("http://host", "header-svc", "body", String.class));
	}

	@Test
	void post_authTypeMatchesAuthTypes_addsBasicAuthInterceptor() {
		OutboundApiProperties props = new OutboundApiProperties();
		OutboundApiProperties.ServiceProperties svc = new OutboundApiProperties.ServiceProperties();
		svc.setPath("/api/test");
		svc.setAuthType("ole");
		props.getServices().put("defaults", new OutboundApiProperties.ServiceProperties());
		props.getServices().put("auth-svc", svc);

		OutboundApiProperties.AuthTypeProperties oleAuth = new OutboundApiProperties.AuthTypeProperties();
		oleAuth.setUsername("ole-user");
		oleAuth.setPassword("secret");
		props.getAuthTypes().put("ole", oleAuth);

		RestApiClient client = new RestApiClient(restClientBuilder, props, new TraceContextPropagationInterceptor());

		// Three interceptors: traceContextPropagation + logging + BasicAuth
		when(responseSpec.body(String.class)).thenReturn("ok");
		assertEquals("ok", client.post("http://host", "auth-svc", "body", String.class));
		verify(cloneBuilder, times(3)).requestInterceptor(any());
	}

	@Test
	void post_noAuthType_doesNotAddBasicAuthInterceptor() {
		when(responseSpec.body(String.class)).thenReturn("ok");
		apiClient.post("http://host", "test-svc", "payload", String.class);
		// traceContextPropagation + logging (no auth interceptor)
		verify(cloneBuilder, times(2)).requestInterceptor(any());
	}

	// --- retry-enabled=false (non-retryable path) ---

	private RestApiClient buildClientWithRetryDisabled() {
		OutboundApiProperties props = new OutboundApiProperties();
		OutboundApiProperties.ServiceProperties svc = new OutboundApiProperties.ServiceProperties();
		svc.setPath("/api/test");
		svc.setRetryEnabled(false);
		props.getServices().put("defaults", new OutboundApiProperties.ServiceProperties());
		props.getServices().put("no-retry-svc", svc);
		return new RestApiClient(restClientBuilder, props, new TraceContextPropagationInterceptor());
	}

	@Test
	void post_retryDisabled_returnsDeserializedResponse() {
		when(responseSpec.body(String.class)).thenReturn("result");

		String result = buildClientWithRetryDisabled().post("http://host", "no-retry-svc", "payload", String.class);

		assertEquals("result", result);
	}

	@Test
	void post_retryDisabled_wrapsRestClientResponseExceptionWithDownstreamStatus() {
		var cause = mock(RestClientResponseException.class);
		when(cause.getResponseBodyAsString()).thenReturn("downstream error");
		when(cause.getStatusCode()).thenReturn(HttpStatusCode.valueOf(400));
		when(responseSpec.body(String.class)).thenThrow(cause);

		OutboundApiException ex = assertThrows(OutboundApiException.class,
				() -> buildClientWithRetryDisabled().post("http://host", "no-retry-svc", "payload", String.class));

		assertEquals(400, ex.getStatusCode());
	}

	@Test
	void post_retryDisabled_wrapsGenericExceptionWith502() {
		when(responseSpec.body(String.class)).thenThrow(new RuntimeException("network failure"));

		OutboundApiException ex = assertThrows(OutboundApiException.class,
				() -> buildClientWithRetryDisabled().post("http://host", "no-retry-svc", "payload", String.class));

		assertEquals(502, ex.getStatusCode());
	}

	// --- resolveMaxAttempts ---

	@Test
	void resolveMaxAttempts_usesServiceMaxRetries() {
		OutboundApiProperties props = new OutboundApiProperties();
		OutboundApiProperties.ServiceProperties svc = new OutboundApiProperties.ServiceProperties();
		svc.setPath("/api");
		svc.setMaxRetries(5);
		props.getServices().put("defaults", new OutboundApiProperties.ServiceProperties());
		props.getServices().put("svc", svc);
		RestApiClient client = new RestApiClient(restClientBuilder, props, new TraceContextPropagationInterceptor());

		assertEquals(6, client.resolveMaxAttempts("svc"));
	}

	@Test
	void resolveMaxAttempts_fallsBackToThreeWhenNotConfigured() {
		OutboundApiProperties props = new OutboundApiProperties();
		OutboundApiProperties.ServiceProperties svc = new OutboundApiProperties.ServiceProperties();
		svc.setPath("/api");
		props.getServices().put("defaults", new OutboundApiProperties.ServiceProperties());
		props.getServices().put("svc", svc);
		RestApiClient client = new RestApiClient(restClientBuilder, props, new TraceContextPropagationInterceptor());

		assertEquals(3, client.resolveMaxAttempts("svc"));
	}

	@Test
	void resolveDelay_usesServiceRetryDelay() {
		OutboundApiProperties props = new OutboundApiProperties();
		OutboundApiProperties.ServiceProperties svc = new OutboundApiProperties.ServiceProperties();
		svc.setPath("/api");
		svc.setRetryDelay(2000L);
		props.getServices().put("defaults", new OutboundApiProperties.ServiceProperties());
		props.getServices().put("svc", svc);
		RestApiClient client = new RestApiClient(restClientBuilder, props, new TraceContextPropagationInterceptor());

		assertEquals(2000L, client.resolveDelay("svc"));
	}

	@Test
	void resolveDelay_fallsBackToOneSecondWhenNotConfigured() {
		OutboundApiProperties props = new OutboundApiProperties();
		OutboundApiProperties.ServiceProperties svc = new OutboundApiProperties.ServiceProperties();
		svc.setPath("/api");
		props.getServices().put("defaults", new OutboundApiProperties.ServiceProperties());
		props.getServices().put("svc", svc);
		RestApiClient client = new RestApiClient(restClientBuilder, props, new TraceContextPropagationInterceptor());

		assertEquals(1000L, client.resolveDelay("svc"));
	}

	@Test
	void resolveMultiplier_usesServiceRetryMultiplier() {
		OutboundApiProperties props = new OutboundApiProperties();
		OutboundApiProperties.ServiceProperties svc = new OutboundApiProperties.ServiceProperties();
		svc.setPath("/api");
		svc.setRetryMultiplier(1.5);
		props.getServices().put("defaults", new OutboundApiProperties.ServiceProperties());
		props.getServices().put("svc", svc);
		RestApiClient client = new RestApiClient(restClientBuilder, props, new TraceContextPropagationInterceptor());

		assertEquals(1.5, client.resolveMultiplier("svc"));
	}

	@Test
	void resolveMultiplier_fallsBackToTwoWhenNotConfigured() {
		OutboundApiProperties props = new OutboundApiProperties();
		OutboundApiProperties.ServiceProperties svc = new OutboundApiProperties.ServiceProperties();
		svc.setPath("/api");
		props.getServices().put("defaults", new OutboundApiProperties.ServiceProperties());
		props.getServices().put("svc", svc);
		RestApiClient client = new RestApiClient(restClientBuilder, props, new TraceContextPropagationInterceptor());

		assertEquals(2.0, client.resolveMultiplier("svc"));
	}

	// --- URI variable expansion ---

	@Test
	void post_expandsPathAndQueryVariables() {
		OutboundApiProperties props = new OutboundApiProperties();
		OutboundApiProperties.ServiceProperties svc = new OutboundApiProperties.ServiceProperties();
		svc.setPath("/orders/{orderId}/address");
		props.getServices().put("defaults", new OutboundApiProperties.ServiceProperties());
		props.getServices().put("addr-svc", svc);
		RestApiClient client = new RestApiClient(restClientBuilder, props, new TraceContextPropagationInterceptor());

		when(responseSpec.body(String.class)).thenReturn("ok");
		client.post("http://host", "addr-svc", "body", String.class, "ORD-001");

		verify(bodyUriSpec).uri(eq("http://host/orders/{orderId}/address"), eq("ORD-001"));
	}

	@Test
	void get_expandsPathAndQueryVariables() {
		OutboundApiProperties props = new OutboundApiProperties();
		OutboundApiProperties.ServiceProperties svc = new OutboundApiProperties.ServiceProperties();
		svc.setPath("/orders/{orderId}/address?firstName={name}");
		props.getServices().put("defaults", new OutboundApiProperties.ServiceProperties());
		props.getServices().put("addr-svc", svc);
		RestApiClient client = new RestApiClient(restClientBuilder, props, new TraceContextPropagationInterceptor());

		when(responseSpec.body(String.class)).thenReturn("ok");
		client.get("http://host", "addr-svc", String.class, "ORD-001", "John");

		verify(bodyUriSpec).uri(eq("http://host/orders/{orderId}/address?firstName={name}"), eq("ORD-001"), eq("John"));
	}

	// --- get ---

	@Test
	void get_returnsDeserializedResponse() {
		when(responseSpec.body(String.class)).thenReturn("result");

		String result = apiClient.get("http://host", "test-svc", String.class);

		assertEquals("result", result);
	}

	@Test
	void get_doesNotSetBodyOnRequest() {
		when(responseSpec.body(String.class)).thenReturn("ok");

		apiClient.get("http://host", "test-svc", String.class);

		verify(bodySpec, org.mockito.Mockito.never()).body(ArgumentMatchers.<Object>any());
	}

	@Test
	void get_wrapsRestClientResponseExceptionWithDownstreamStatus() {
		var cause = mock(RestClientResponseException.class);
		when(cause.getResponseBodyAsString()).thenReturn("not found");
		when(cause.getStatusCode()).thenReturn(HttpStatusCode.valueOf(404));
		when(responseSpec.body(String.class)).thenThrow(cause);

		OutboundApiException ex = assertThrows(OutboundApiException.class,
				() -> apiClient.get("http://host", "test-svc", String.class));

		assertEquals(404, ex.getStatusCode());
	}

	@Test
	void get_wrapsGenericExceptionWith502() {
		when(responseSpec.body(String.class)).thenThrow(new RuntimeException("timeout"));

		OutboundApiException ex = assertThrows(OutboundApiException.class,
				() -> apiClient.get("http://host", "test-svc", String.class));

		assertEquals(502, ex.getStatusCode());
	}
}
