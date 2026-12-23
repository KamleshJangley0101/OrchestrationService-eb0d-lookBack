package com.jlg.orchestration.client.interceptor;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.net.URI;
import java.nio.charset.StandardCharsets;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.client.ClientHttpRequestExecution;
import org.springframework.http.client.ClientHttpResponse;
import org.springframework.util.StreamUtils;

class OutboundApiLoggingInterceptorErrorBodyTest {

	private final OutboundApiLoggingInterceptor interceptor = new OutboundApiLoggingInterceptor();

	private static HttpRequest request() {
		HttpRequest req = mock(HttpRequest.class);
		when(req.getMethod()).thenReturn(HttpMethod.POST);
		when(req.getURI()).thenReturn(URI.create("http://ole.example.com/api/v1/orders/orderSubmit"));
		when(req.getHeaders()).thenReturn(new HttpHeaders());
		return req;
	}

	private static ClientHttpResponse response(HttpStatus status, IOException bodyFailure, String body) throws IOException {
		ClientHttpResponse res = mock(ClientHttpResponse.class);
		when(res.getStatusCode()).thenReturn(status);
		when(res.getHeaders()).thenReturn(new HttpHeaders());
		if (bodyFailure != null) {
			when(res.getBody()).thenThrow(bodyFailure);
		} else {
			when(res.getBody()).thenReturn(new ByteArrayInputStream(body.getBytes(StandardCharsets.UTF_8)));
		}
		return res;
	}

	@Test
	void unreadableErrorBody_preservesStatusInsteadOfThrowing() throws IOException {
		ClientHttpResponse res = response(HttpStatus.BAD_REQUEST, new IOException("Server returned HTTP response code: 400"), null);
		ClientHttpRequestExecution exec = mock(ClientHttpRequestExecution.class);
		when(exec.execute(any(), any())).thenReturn(res);

		ClientHttpResponse result = interceptor.intercept(request(), new byte[0], exec);

		assertThat(result.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
		assertThat(StreamUtils.copyToByteArray(result.getBody())).isEmpty();
	}

	@Test
	void errorBody_isBufferedAndReadableByCaller() throws IOException {
		ClientHttpResponse res = response(HttpStatus.BAD_REQUEST, null, "{\"errorDescription\":\"invalid shipTo\"}");
		ClientHttpRequestExecution exec = mock(ClientHttpRequestExecution.class);
		when(exec.execute(any(), any())).thenReturn(res);

		ClientHttpResponse result = interceptor.intercept(request(), new byte[0], exec);

		assertThat(StreamUtils.copyToString(result.getBody(), StandardCharsets.UTF_8)).contains("invalid shipTo");
	}

	@Test
	void unreadableSuccessBody_stillThrows() throws IOException {
		ClientHttpResponse res = response(HttpStatus.OK, new IOException("boom"), null);
		ClientHttpRequestExecution exec = mock(ClientHttpRequestExecution.class);
		when(exec.execute(any(), any())).thenReturn(res);

		assertThatThrownBy(() -> interceptor.intercept(request(), new byte[0], exec)).isInstanceOf(IOException.class);
	}
}

