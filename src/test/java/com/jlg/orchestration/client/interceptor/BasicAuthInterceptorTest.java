package com.jlg.orchestration.client.interceptor;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Base64;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpRequest;
import org.springframework.http.client.ClientHttpRequestExecution;
import org.springframework.http.client.ClientHttpResponse;

@ExtendWith(MockitoExtension.class)
class BasicAuthInterceptorTest {

	@Mock HttpRequest request;
	@Mock ClientHttpRequestExecution execution;
	@Mock ClientHttpResponse response;

	@BeforeEach
	void setUp() throws IOException {
		when(execution.execute(any(), any())).thenReturn(response);
	}

	@Test
	void intercept_setsAuthorizationHeaderWhenAbsent() throws IOException {
		HttpHeaders headers = new HttpHeaders();
		when(request.getHeaders()).thenReturn(headers);

		new BasicAuthInterceptor("user", "pass").intercept(request, new byte[0], execution);

		String expected = "Basic " + Base64.getEncoder()
				.encodeToString("user:pass".getBytes(StandardCharsets.UTF_8));
		assertEquals(expected, headers.getFirst(HttpHeaders.AUTHORIZATION));
	}

	@Test
	void intercept_doesNotOverwriteExistingAuthorizationHeader() throws IOException {
		HttpHeaders headers = new HttpHeaders();
		headers.set(HttpHeaders.AUTHORIZATION, "Bearer existing-token");
		when(request.getHeaders()).thenReturn(headers);

		new BasicAuthInterceptor("user", "pass").intercept(request, new byte[0], execution);

		assertEquals("Bearer existing-token", headers.getFirst(HttpHeaders.AUTHORIZATION));
	}

	@Test
	void intercept_alwaysExecutesDownstreamRequest() throws IOException {
		when(request.getHeaders()).thenReturn(new HttpHeaders());

		new BasicAuthInterceptor("user", "pass").intercept(request, new byte[0], execution);

		verify(execution).execute(request, new byte[0]);
	}

	@Test
	void encodedCredentials_areBase64OfUsernameColonPassword() throws IOException {
		HttpHeaders headers = new HttpHeaders();
		when(request.getHeaders()).thenReturn(headers);

		new BasicAuthInterceptor("admin", "s3cr3t").intercept(request, new byte[0], execution);

		String auth = headers.getFirst(HttpHeaders.AUTHORIZATION);
		assertNotNull(auth);
		String decoded = new String(Base64.getDecoder().decode(auth.replace("Basic ", "")), StandardCharsets.UTF_8);
		assertEquals("admin:s3cr3t", decoded);
	}

	@Test
	void intercept_returnsResponseFromExecution() throws IOException {
		when(request.getHeaders()).thenReturn(new HttpHeaders());

		ClientHttpResponse result = new BasicAuthInterceptor("u", "p").intercept(request, new byte[0], execution);

		assertEquals(response, result);
	}
}
