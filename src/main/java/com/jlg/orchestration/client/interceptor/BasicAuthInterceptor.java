package com.jlg.orchestration.client.interceptor;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Base64;

import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpRequest;
import org.springframework.http.client.ClientHttpRequestExecution;
import org.springframework.http.client.ClientHttpRequestInterceptor;
import org.springframework.http.client.ClientHttpResponse;

/**
 * Adds an {@code Authorization: Basic <credentials>} header to every outbound request.
 * Credentials are Base64-encoded once at construction time. The header is only set
 * when it is not already present, so an explicit header in the service config takes precedence.
 */
public class BasicAuthInterceptor implements ClientHttpRequestInterceptor {

	private final String encodedCredentials;

	/**
	 * @param username plain-text username
	 * @param password plain-text password
	 */
	public BasicAuthInterceptor(String username, String password) {
		this.encodedCredentials = "Basic " + Base64.getEncoder()
				.encodeToString((username + ":" + password).getBytes(StandardCharsets.UTF_8));
	}

	@Override
	public ClientHttpResponse intercept(HttpRequest request, byte[] body, ClientHttpRequestExecution execution)
			throws IOException {
		if (request.getHeaders().get(HttpHeaders.AUTHORIZATION) == null) {
			request.getHeaders().set(HttpHeaders.AUTHORIZATION, encodedCredentials);
		}
		return execution.execute(request, body);
	}
}