package com.jlg.orchestration.filter;

import java.io.BufferedReader;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;

import com.jlg.orchestration.client.interceptor.OutboundApiLoggingInterceptor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.util.StreamUtils;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.util.ContentCachingResponseWrapper;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ReadListener;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletInputStream;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletRequestWrapper;
import jakarta.servlet.http.HttpServletResponse;

/**
 * Logs every inbound HTTP request and response in the same format as
 * {@link OutboundApiLoggingInterceptor}.
 * The request body is read eagerly so the log entry appears before any outbound
 * calls made during the request. The body is replayed to downstream via a wrapper.
 * Logging behaviour is controlled by {@link InboundApiProperties}.
 */
@Component
@Order(2)
public class InboundApiLoggingFilter extends OncePerRequestFilter {

	private static final Logger log = LoggerFactory.getLogger(InboundApiLoggingFilter.class);

	/** Maximum bytes logged per body; does not limit what the downstream receives. */
	private static final int LOG_BODY_LIMIT = 64 * 1024;

	private final InboundApiProperties inboundApiProperties;

	/** @param inboundApiProperties per-path logging flags resolved from {@code api-inbound.services.*} */
	public InboundApiLoggingFilter(InboundApiProperties inboundApiProperties) {
		this.inboundApiProperties = inboundApiProperties;
	}

	/**
	 * Wraps the response for body caching, optionally buffers the request body, then
	 * delegates to the filter chain and logs request/response in a {@code finally} block.
	 *
	 * @param request     inbound servlet request
	 * @param response    servlet response, wrapped internally for body capture
	 * @param filterChain remaining filter chain
	 * @throws ServletException if the chain throws a servlet error
	 * @throws IOException      if reading the request or writing the response fails
	 */
	@Override
	protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
			FilterChain filterChain) throws ServletException, IOException {

		log.trace("InboundApiLoggingFilter invoked: {} {}", request.getMethod(), request.getRequestURI());
		InboundApiProperties.LoggingProperties lp = inboundApiProperties.resolve(request.getRequestURI(), request.getMethod());
		log.trace("Resolved logging flags for {} {}: logReq={} logReqPayload={} logRes={} logResPayload={}",
				request.getMethod(), request.getRequestURI(),
				lp.isLogRequest(), lp.isLogReqPayload(), lp.isLogResponse(), lp.isLogResPayload());
		ContentCachingResponseWrapper wrappedResponse = new ContentCachingResponseWrapper(response);

		final HttpServletRequest chainRequest;
		final byte[] requestBody;
		if (lp.isLogRequest() && lp.isLogReqPayload()) {
			requestBody = StreamUtils.copyToByteArray(request.getInputStream());
			log.trace("Buffered request body: {} bytes for {} {}", requestBody.length, request.getMethod(), request.getRequestURI());
			chainRequest = new ReplayableBodyRequestWrapper(request, requestBody);
		} else {
			log.trace("Skipping request body buffer (logRequest={} logReqPayload={})", lp.isLogRequest(), lp.isLogReqPayload());
			requestBody = new byte[0];
			chainRequest = request;
		}

		logRequest(request, requestBody, lp);

		long start = System.nanoTime();
		try {
			filterChain.doFilter(chainRequest, wrappedResponse);
		} finally {
			long elapsedMs = (System.nanoTime() - start) / 1_000_000;
			log.trace("Filter chain completed in {}ms for {} {}", elapsedMs, request.getMethod(), request.getRequestURI());
			logResponse(request, wrappedResponse, elapsedMs, lp);
			// copy cached body back to the real response stream
			wrappedResponse.copyBodyToResponse();
		}
	}

	/**
	 * Emits a DEBUG log entry for the inbound request when {@code logRequest} is enabled.
	 * Includes the body only when {@code logReqPayload} is enabled; body is truncated to
	 * {@link #LOG_BODY_LIMIT} bytes.
	 *
	 * @param request  original (unwrapped) request used for metadata
	 * @param body     pre-read request body bytes; empty when payload logging is off
	 * @param lp       resolved logging flags for this request path
	 */
	private void logRequest(HttpServletRequest request, byte[] body, InboundApiProperties.LoggingProperties lp) {
		if (!lp.isLogRequest() || !log.isDebugEnabled()) {
			log.trace("Request logging suppressed for {} {}", request.getMethod(), request.getRequestURI());
			return;
		}
		if (lp.isLogReqPayload()) {
			String bodyStr = new String(body, 0, Math.min(body.length, LOG_BODY_LIMIT), StandardCharsets.UTF_8);
			log.debug("Inbound API Request: {} {} | Params: {} | Headers: {} | Body: {}",
					request.getMethod(), request.getRequestURI(),
					queryParams(request), buildHeaderString(request),
					singleLine(bodyStr));
		} else {
			log.debug("Inbound API Request: {} {} | Params: {} | Headers: {}",
					request.getMethod(), request.getRequestURI(),
					queryParams(request), buildHeaderString(request));
		}
	}

	/**
	 * Emits a DEBUG log entry for the inbound response when {@code logResponse} is enabled.
	 * Includes the body only when {@code logResPayload} is enabled; body is truncated to
	 * {@link #LOG_BODY_LIMIT} bytes.
	 *
	 * @param request   original request used for method and URI metadata
	 * @param response  caching wrapper that holds the buffered response body
	 * @param elapsedMs wall-clock time from filter entry to chain completion
	 * @param lp        resolved logging flags for this request path
	 */
	private void logResponse(HttpServletRequest request, ContentCachingResponseWrapper response,
			long elapsedMs, InboundApiProperties.LoggingProperties lp) {
		if (!lp.isLogResponse() || !log.isDebugEnabled()) {
			log.trace("Response logging suppressed for {} {}", request.getMethod(), request.getRequestURI());
			return;
		}
		if (lp.isLogResPayload()) {
			byte[] bodyBytes = response.getContentAsByteArray();
			String body = new String(bodyBytes, 0, Math.min(bodyBytes.length, LOG_BODY_LIMIT), StandardCharsets.UTF_8);
			log.debug("Inbound API Response: {} {} | Params: {} | Status: {} | Time: {}ms | Body: {}",
					request.getMethod(), request.getRequestURI(),
					queryParams(request), response.getStatus(), elapsedMs,
					singleLine(body));
		} else {
			log.debug("Inbound API Response: {} {} | Params: {} | Status: {} | Time: {}ms",
					request.getMethod(), request.getRequestURI(),
					queryParams(request), response.getStatus(), elapsedMs);
		}
	}

	/** Returns the query string, or {@code "-"} when absent. */
	private static String queryParams(HttpServletRequest request) {
		String query = request.getQueryString();
		return query != null ? query : "-";
	}

	/**
	 * Collapses a payload onto a single log line by removing the line breaks and indentation
	 * used by pretty-printed JSON. Runs of whitespace are reduced to one space, so single
	 * spaces inside JSON string values (for example {@code "PARTIAL & B/O"}) are preserved.
	 *
	 * @param body raw payload as sent or received; may be blank
	 * @return the payload on one line, or {@code "-"} when blank
	 */
	private static String singleLine(String body) {
		if (body == null || body.isBlank()) {
			return "-";
		}
		return body.replaceAll("\\s+", " ").trim();
	}

	/** Builds a header map string, masking the Authorization value to last 4 characters. */
	private static String buildHeaderString(HttpServletRequest request) {
		StringBuilder sb = new StringBuilder("{");
		java.util.Collections.list(request.getHeaderNames()).forEach(name -> {
			if (sb.length() > 1) sb.append(", ");
			sb.append(name).append('=');
			if ("Authorization".equalsIgnoreCase(name)) {
				String val = request.getHeader(name);
				String masked = val != null && val.length() > 4 ? "****" + val.substring(val.length() - 4) : "****";
				sb.append(masked);
			} else {
				sb.append(request.getHeader(name));
			}
		});
		sb.append('}');
		return sb.toString();
	}

	/** Replays a pre-read body byte array as a fresh stream on every {@link #getInputStream()} call. */
	private static class ReplayableBodyRequestWrapper extends HttpServletRequestWrapper {

		private final byte[] body;

		ReplayableBodyRequestWrapper(HttpServletRequest request, byte[] body) {
			super(request);
			this.body = body;
		}

		@Override
		public ServletInputStream getInputStream() {
			ByteArrayInputStream bis = new ByteArrayInputStream(body);
			return new ServletInputStream() {
				@Override public int read() { return bis.read(); }
				@Override public int read(byte[] b, int off, int len) { return bis.read(b, off, len); }
				@Override public boolean isFinished() { return bis.available() == 0; }
				@Override public boolean isReady() { return true; }
				@Override public void setReadListener(ReadListener listener) {
					throw new UnsupportedOperationException();
				}
			};
		}

		@Override
		public BufferedReader getReader() {
			String enc = getCharacterEncoding();
			return new BufferedReader(new InputStreamReader(getInputStream(),
					enc != null ? java.nio.charset.Charset.forName(enc) : StandardCharsets.UTF_8));
		}
	}
}

