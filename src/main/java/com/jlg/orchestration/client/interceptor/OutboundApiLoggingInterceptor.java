package com.jlg.orchestration.client.interceptor;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpRequest;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.client.ClientHttpRequestExecution;
import org.springframework.http.client.ClientHttpRequestInterceptor;
import org.springframework.http.client.ClientHttpResponse;
import org.springframework.util.StreamUtils;

/**
 * {@link ClientHttpRequestInterceptor} that logs outbound HTTP requests and responses.
 * Logging is configured per service via four flags:
 * {@code log-request} / {@code log-response} gate the entire entry;
 * {@code log-req-payload} / {@code log-res-payload} control body inclusion.
 * When a payload flag is {@code false}, the URL, method, and headers are still logged.
 * The response body is always buffered so the caller can read it regardless of logging.
 */
public class OutboundApiLoggingInterceptor implements ClientHttpRequestInterceptor {

	private static final Logger logger = LoggerFactory.getLogger(OutboundApiLoggingInterceptor.class);

	private final boolean logRequest;
	private final boolean logResponse;
	private final boolean logReqPayload;
	private final boolean logResPayload;

	/** Default constructor — logs everything including payloads. */
	public OutboundApiLoggingInterceptor() {
		this(true, true, true, true);
	}

	/**
	 * @param logRequest     whether to log the outbound request (method, URL, headers)
	 * @param logResponse    whether to log the response (status, elapsed time, headers)
	 * @param logReqPayload  whether to include the request body in the log entry
	 * @param logResPayload  whether to include the response body in the log entry
	 */
	public OutboundApiLoggingInterceptor(boolean logRequest, boolean logResponse,
			boolean logReqPayload, boolean logResPayload) {
		this.logRequest = logRequest;
		this.logResponse = logResponse;
		this.logReqPayload = logReqPayload;
		this.logResPayload = logResPayload;
	}

	/**
	 * Logs the request (if enabled), executes it, then buffers and logs the response.
	 *
	 * @param request   outbound request metadata
	 * @param body      serialized request body
	 * @param execution delegate that performs the actual HTTP call
	 * @return a buffered response wrapper so the caller can still read the body
	 * @throws IOException if the underlying HTTP call fails
	 */
	@Override
	public ClientHttpResponse intercept(HttpRequest request, byte[] body, ClientHttpRequestExecution execution)
			throws IOException {
		logger.trace("Outbound interceptor invoked: {} {}", request.getMethod(), request.getURI());
		if (logRequest) {
			String url = baseUrl(request);
			String params = queryParams(request);
			if (logReqPayload) {
				logger.debug("Outbound API Request: {} {} | Params: {} | Headers: {} | Body: {}",
						request.getMethod(), url, params,
						maskHeaders(request.getHeaders()), new String(body, StandardCharsets.UTF_8));
			} else {
				logger.debug("Outbound API Request: {} {} | Params: {} | Headers: {}",
						request.getMethod(), url, params, maskHeaders(request.getHeaders()));
			}
		} else {
			logger.trace("Request logging suppressed for {} {}", request.getMethod(), request.getURI());
		}
		long start = System.nanoTime();
		logger.trace("Executing outbound call to {}", request.getURI());
		ClientHttpResponse response = execution.execute(request, body);
		long elapsedMs = (System.nanoTime() - start) / 1_000_000;
		logger.trace("Received response from {} in {}ms", request.getURI(), elapsedMs);
		return bufferAndLog(request, response, elapsedMs);
	}

	/**
	 * Reads the entire response body into memory, logs it (if enabled), and returns a
	 * {@link BufferedResponse} so the caller can read the body again.
	 */
	private ClientHttpResponse bufferAndLog(HttpRequest request, ClientHttpResponse response, long elapsedMs) throws IOException {
		HttpStatusCode status = response.getStatusCode();
		byte[] responseBody;
		try {
			responseBody = StreamUtils.copyToByteArray(response.getBody());
		} catch (IOException ex) {
			// HttpURLConnection throws on getInputStream() for 4xx/5xx with no error stream;
			// swallow it so Spring's status handler raises a RestClientResponseException that keeps
			// the downstream status, instead of a ResourceAccessException that we'd map to 502.
			if (!status.isError()) {
				throw ex;
			}
			logger.trace("No readable error body from {} (status {}): {}", request.getURI(), status, ex.getMessage());
			responseBody = new byte[0];
		}
		if (status.isError()) {
			// failures are always logged at ERROR, independent of the DEBUG payload flags
			logger.error("Outbound API Error Response: {} {} | Params: {} | Status: {} | Time: {}ms | Headers: {} | Body: {}",
					request.getMethod(), baseUrl(request), queryParams(request), status, elapsedMs,
					maskHeaders(response.getHeaders()),
					responseBody.length == 0 ? "-" : new String(responseBody, StandardCharsets.UTF_8));
		}
		logger.trace("Buffered response body: {} bytes from {}", responseBody.length, request.getURI());
		if (logResponse) {
			String url = baseUrl(request);
			String params = queryParams(request);
			if (logResPayload) {
				logger.debug("Outbound API Response: {} {} | Params: {} | Status: {} | Time: {}ms | Headers: {} | Body: {}",
						request.getMethod(), url, params, status, elapsedMs,
						maskHeaders(response.getHeaders()), new String(responseBody, StandardCharsets.UTF_8));
			} else {
				logger.debug("Outbound API Response: {} {} | Params: {} | Status: {} | Time: {}ms | Headers: {}",
						request.getMethod(), url, params, status, elapsedMs,
						maskHeaders(response.getHeaders()));
			}
		} else {
			logger.trace("Response logging suppressed for {} {}", request.getMethod(), request.getURI());
		}
		return new BufferedResponse(response, responseBody);
	}

	/** Masks the Authorization header value, retaining only the last 4 characters. */
	private static String maskHeaders(HttpHeaders headers) {
		StringBuilder sb = new StringBuilder("[");
		headers.forEach((name, values) -> {
			if (sb.length() > 1) sb.append(", ");
			sb.append(name).append(":");
			if ("Authorization".equalsIgnoreCase(name)) {
				String val = values.isEmpty() ? "" : values.get(0);
				String masked = val.length() > 4 ? "****" + val.substring(val.length() - 4) : "****";
				sb.append("[").append(masked).append("]");
			} else {
				sb.append(values);
			}
		});
		return sb.append("]").toString();
	}

	/** Returns the URL without query string for log readability. */
	private static String baseUrl(HttpRequest request) {
		java.net.URI uri = request.getURI();
		return uri.getScheme() + "://" + uri.getAuthority() + uri.getPath();
	}

	/** Returns the query string, or {@code "-"} when absent. */
	private static String queryParams(HttpRequest request) {
		String query = request.getURI().getQuery();
		return query != null ? query : "-";
	}

	// Wraps the response so the body can be read again after logging consumes the stream
	private record BufferedResponse(ClientHttpResponse delegate, byte[] body) implements ClientHttpResponse {

		@Override
		public InputStream getBody() {
			return new ByteArrayInputStream(body);
		}

		@Override
		public HttpHeaders getHeaders() {
			return delegate.getHeaders();
		}

		@Override
		public HttpStatusCode getStatusCode() throws IOException {
			return delegate.getStatusCode();
		}

		@Override
		public String getStatusText() throws IOException {
			return delegate.getStatusText();
		}

		@Override
		public void close() {
			delegate.close();
		}
	}
}
