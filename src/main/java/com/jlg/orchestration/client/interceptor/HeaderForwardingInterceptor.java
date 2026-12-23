package com.jlg.orchestration.client.interceptor;

import java.io.IOException;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpRequest;
import org.springframework.http.client.ClientHttpRequestExecution;
import org.springframework.http.client.ClientHttpRequestInterceptor;
import org.springframework.http.client.ClientHttpResponse;
import org.springframework.web.context.request.RequestAttributes;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import jakarta.servlet.http.HttpServletRequest;

/**
 * Forwards nominated inbound HTTP request headers to every outbound {@link org.springframework.web.client.RestClient} call.
 * Header values are read from {@link RequestContextHolder} at intercept time, so the
 * interceptor is safe to share as a singleton across cached {@link org.springframework.web.client.RestClient} instances.
 */
public class HeaderForwardingInterceptor implements ClientHttpRequestInterceptor {

	private static final Logger log = LoggerFactory.getLogger(HeaderForwardingInterceptor.class);

	private final List<String> headerNames;

	/** @param headerNames list of header names to forward from the inbound servlet request */
	public HeaderForwardingInterceptor(List<String> headerNames) {
		this.headerNames = List.copyOf(headerNames);
	}

	/** @param headerNames vararg header names to forward from the inbound servlet request */
	public HeaderForwardingInterceptor(String... headerNames) {
		this.headerNames = List.of(headerNames);
	}

	/**
	 * For each configured header name, copies the value from the current inbound servlet
	 * request onto the outbound request. Headers that are absent or blank are silently skipped.
	 * If there is no servlet request context (e.g. a scheduled task), all forwarding is skipped.
	 *
	 * @param request   outbound request whose headers will be mutated
	 * @param body      serialized request body, passed through unchanged
	 * @param execution next interceptor or the actual HTTP transport
	 * @return the downstream response
	 * @throws IOException if the underlying HTTP call fails
	 */
	@Override
	public ClientHttpResponse intercept(HttpRequest request, byte[] body, ClientHttpRequestExecution execution)
			throws IOException {
		RequestAttributes attrs = RequestContextHolder.getRequestAttributes();
		if (attrs instanceof ServletRequestAttributes sra) {
			HttpServletRequest inbound = sra.getRequest();
			headerNames.forEach(name -> {
				String value = inbound.getHeader(name);
				if (value != null && !value.isBlank()) {
					request.getHeaders().set(name, value);
					log.trace("Forwarded header {} to {} {}", name, request.getMethod(), request.getURI());
				} else {
					log.trace("Header {} absent or blank — not forwarded to {} {}", name, request.getMethod(), request.getURI());
				}
			});
		} else {
			log.trace("No servlet request context — skipping header forwarding for {} {}", request.getMethod(), request.getURI());
		}
		return execution.execute(request, body);
	}
}
