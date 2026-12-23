package com.jlg.orchestration.client.interceptor;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.net.URI;
import java.nio.charset.StandardCharsets;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpRequest;
import org.springframework.http.client.ClientHttpRequestExecution;
import org.springframework.http.client.ClientHttpResponse;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class OutboundApiLoggingInterceptorTest {

	final OutboundApiLoggingInterceptor interceptor = new OutboundApiLoggingInterceptor();

	@Mock HttpRequest request;
	@Mock ClientHttpRequestExecution execution;
	@Mock ClientHttpResponse delegate;

	@BeforeEach
	void setUp() throws IOException {
		when(request.getMethod()).thenReturn(HttpMethod.POST);
		when(request.getURI()).thenReturn(URI.create("http://example.com/api"));
		when(request.getHeaders()).thenReturn(new HttpHeaders());
		when(delegate.getStatusCode()).thenReturn(HttpStatus.OK);
		when(delegate.getBody()).thenReturn(new ByteArrayInputStream("response".getBytes(StandardCharsets.UTF_8)));
		when(delegate.getHeaders()).thenReturn(new HttpHeaders());
		when(execution.execute(any(), any())).thenReturn(delegate);
	}

	@Test
	void intercept_executesDownstreamRequest() throws IOException {
		interceptor.intercept(request, "payload".getBytes(StandardCharsets.UTF_8), execution);
		verify(execution).execute(eq(request), any());
	}

	@Test
	void intercept_returnsNonNullBufferedResponse() throws IOException {
		ClientHttpResponse result = interceptor.intercept(request, new byte[0], execution);
		assertNotNull(result);
	}

	@Test
	void intercept_bufferedBodyCanBeReadMultipleTimes() throws IOException {
		when(delegate.getBody()).thenReturn(new ByteArrayInputStream("hello".getBytes(StandardCharsets.UTF_8)));

		ClientHttpResponse result = interceptor.intercept(request, new byte[0], execution);

		String first = new String(result.getBody().readAllBytes(), StandardCharsets.UTF_8);
		String second = new String(result.getBody().readAllBytes(), StandardCharsets.UTF_8);
		assertEquals("hello", first);
		assertEquals("hello", second);
	}

	@Test
	void intercept_bufferedResponseDelegatesHeaders() throws IOException {
		HttpHeaders headers = new HttpHeaders();
		headers.add("X-Trace", "abc123");
		when(delegate.getHeaders()).thenReturn(headers);

		ClientHttpResponse result = interceptor.intercept(request, new byte[0], execution);

		assertEquals("abc123", result.getHeaders().getFirst("X-Trace"));
	}

	@Test
	void intercept_bufferedResponseDelegatesStatusCode() throws IOException {
		when(delegate.getStatusCode()).thenReturn(HttpStatus.CREATED);

		ClientHttpResponse result = interceptor.intercept(request, new byte[0], execution);

		assertEquals(HttpStatus.CREATED, result.getStatusCode());
	}

	@Test
	void intercept_bufferedResponseDelegatesStatusText() throws IOException {
		when(delegate.getStatusText()).thenReturn("Created");

		ClientHttpResponse result = interceptor.intercept(request, new byte[0], execution);

		assertEquals("Created", result.getStatusText());
	}

	@Test
	void intercept_bufferedResponseDelegatesClose() throws IOException {
		ClientHttpResponse result = interceptor.intercept(request, new byte[0], execution);
		result.close();
		verify(delegate).close();
	}

	@Test
	void intercept_bodyStillBufferedWhenPayloadLoggingDisabled() throws IOException {
		var noPayload = new OutboundApiLoggingInterceptor(true, true, false, false);
		when(delegate.getBody()).thenReturn(new ByteArrayInputStream("secret".getBytes(StandardCharsets.UTF_8)));

		ClientHttpResponse result = noPayload.intercept(request, "body".getBytes(), execution);

		// response body must be readable even when payload logging is off
		assertEquals("secret", new String(result.getBody().readAllBytes(), StandardCharsets.UTF_8));
	}

	@Test
	void intercept_executesDownstreamEvenWhenLoggingFullyDisabled() throws IOException {
		var silent = new OutboundApiLoggingInterceptor(false, false, false, false);

		silent.intercept(request, "payload".getBytes(), execution);

		verify(execution).execute(eq(request), any());
	}
}
