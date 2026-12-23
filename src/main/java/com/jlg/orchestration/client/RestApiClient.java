package com.jlg.orchestration.client;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.util.CollectionUtils;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

import com.jlg.orchestration.exception.OutboundApiException;
import com.jlg.orchestration.client.interceptor.BasicAuthInterceptor;
import com.jlg.orchestration.client.interceptor.HeaderForwardingInterceptor;
import com.jlg.orchestration.client.interceptor.OutboundApiLoggingInterceptor;
import com.jlg.orchestration.client.interceptor.TraceContextPropagationInterceptor;

import org.springframework.retry.annotation.Backoff;
import org.springframework.retry.annotation.Recover;
import org.springframework.retry.annotation.Retryable;

/**
 * Generic HTTP client for GET and POST requests against configured downstream services.
 *
 * <p>Behaviour is driven entirely by {@link OutboundApiProperties}:
 * <ul>
 *   <li>Per-service settings (timeouts, auth, headers, logging) are resolved via
 *       {@code api-outbound.services.&lt;name&gt;.*}, falling back to
 *       {@code api-outbound.services.defaults.*}.</li>
 *   <li>When {@code retry-enabled=true} (the default), 5xx failures are retried with
 *       exponential back-off. The attempt count is taken from {@code api-outbound.services.&lt;name&gt;.max-retries},
 *       falling back to {@code api.retry.max-attempts} when not set.
 *       4xx errors are never retried.</li>
 *   <li>A {@link RestClient} instance is cached per resolved URL to avoid rebuilding
 *       the interceptor chain on every call.</li>
 * </ul>
 *
 * <p><b>Retry routing:</b> {@code post()} and {@code get()} check {@code retryEnabled}
 * and delegate to the {@code @Retryable} variants ({@code postRetryable} / {@code getRetryable})
 * through the Spring AOP proxy ({@code self}) so the retry advice applies correctly.
 */
@Component
public class RestApiClient {

	private static final Logger logger = LoggerFactory.getLogger(RestApiClient.class);

	private final RestClient.Builder restClientBuilder;
	private final OutboundApiProperties outboundApiProperties;
	private final TraceContextPropagationInterceptor traceContextPropagationInterceptor;
	private final ConcurrentHashMap<String, RestClient> clientCache = new ConcurrentHashMap<>();

	// Spring proxy reference — null in unit tests, injected in production for @Retryable AOP
	@Lazy @Autowired RestApiClient self;

	/**
	 * @param restClientBuilder                  shared builder cloned per service to avoid cross-contamination
	 * @param outboundApiProperties               per-service HTTP settings from {@code api-outbound.services.*}
	 * @param traceContextPropagationInterceptor  always-first interceptor that forwards trace and session headers
	 */
	public RestApiClient(RestClient.Builder restClientBuilder, OutboundApiProperties outboundApiProperties,
			TraceContextPropagationInterceptor traceContextPropagationInterceptor) {
		this.restClientBuilder = restClientBuilder;
		this.outboundApiProperties = outboundApiProperties;
		this.traceContextPropagationInterceptor = traceContextPropagationInterceptor;
	}

	/**
	 * Sends a POST request to the named downstream service.
	 * Routes to {@link #postRetryable} (via the Spring AOP proxy) when {@code retry-enabled=true},
	 * or calls {@link #execute} directly when retries are disabled for the service.
	 *
	 * @param <T>          expected response body type
	 * @param baseUrl      base URL of the target service; {@code null} or blank defers to the configured path
	 * @param serviceName  key under {@code api-outbound.services.*}
	 * @param requestBody  serialized as the JSON request body
	 * @param responseType class token for response deserialization
	 * @param uriVariables positional values substituted into {@code {placeholders}} in the resolved URL
	 * @return deserialized response body
	 * @throws OutboundApiException with the downstream HTTP status, or 502 if unreachable
	 */
	public <T> T post(String baseUrl, String serviceName, Object requestBody, Class<T> responseType, Object... uriVariables) {
		OutboundApiProperties.ServiceProperties api = outboundApiProperties.getService(serviceName);
		if (api.isRetryEnabled()) {
			RestApiClient proxy = self != null ? self : this;
			return proxy.postRetryable(baseUrl, serviceName, requestBody, responseType, uriVariables);
		}
		return execute(HttpMethod.POST, baseUrl, serviceName, requestBody, responseType, uriVariables);
	}

	/** Spring Retry entry point for POST — must be {@code public} for AOP proxy to intercept. */
	@Retryable(
			retryFor = OutboundApiException.class,
			exceptionExpression = "statusCode >= 500",
			maxAttemptsExpression = "@restApiClient.resolveMaxAttempts(#p1)",
			backoff = @Backoff(delayExpression = "@restApiClient.resolveDelay(#p1)",
					multiplierExpression = "@restApiClient.resolveMultiplier(#p1)", random = true)
	)
	public <T> T postRetryable(String baseUrl, String serviceName, Object requestBody, Class<T> responseType, Object... uriVariables) {
		return execute(HttpMethod.POST, baseUrl, serviceName, requestBody, responseType, uriVariables);
	}

	/** Invoked by Spring Retry after all POST attempts are exhausted; surfaces 503 to callers. */
	@Recover
	public <T> T recoverPost(OutboundApiException ex,
			String baseUrl, String serviceName, Object requestBody, Class<T> responseType, Object... uriVariables) {
		if (ex.getStatusCode() < 500) {
			throw ex;
		}
		logger.error("All retry attempts exhausted for {}: {}", serviceName, ex.getMessage());
		throw new OutboundApiException("Service " + serviceName + " unavailable after retries", 503);
	}

	/**
	 * Sends a GET request to the named downstream service.
	 * Routes to {@link #getRetryable} (via the Spring AOP proxy) when {@code retry-enabled=true},
	 * or calls {@link #execute} directly when retries are disabled.
	 *
	 * @param <T>          expected response body type
	 * @param baseUrl      base URL of the target service; {@code null} or blank defers to the configured path
	 * @param serviceName  key under {@code api-outbound.services.*}
	 * @param responseType class token for response deserialization
	 * @param uriVariables positional values substituted into {@code {placeholders}} in the resolved URL
	 * @return deserialized response body
	 * @throws OutboundApiException with the downstream HTTP status, or 502 if unreachable
	 */
	public <T> T get(String baseUrl, String serviceName, Class<T> responseType, Object... uriVariables) {
		OutboundApiProperties.ServiceProperties api = outboundApiProperties.getService(serviceName);
		if (api.isRetryEnabled()) {
			RestApiClient proxy = self != null ? self : this;
			return proxy.getRetryable(baseUrl, serviceName, responseType, uriVariables);
		}
		return execute(HttpMethod.GET, baseUrl, serviceName, null, responseType, uriVariables);
	}

	/** Spring Retry entry point for GET — must be {@code public} for AOP proxy to intercept. */
	@Retryable(
			retryFor = OutboundApiException.class,
			// only retry on 5xx (≥500); let 4xx propagate immediately
			exceptionExpression = "statusCode >= 500",
			maxAttemptsExpression = "@restApiClient.resolveMaxAttempts(#p1)",
			backoff = @Backoff(delayExpression = "@restApiClient.resolveDelay(#p1)",
					multiplierExpression = "@restApiClient.resolveMultiplier(#p1)", random = true)
	)
	public <T> T getRetryable(String baseUrl, String serviceName, Class<T> responseType, Object... uriVariables) {
		return execute(HttpMethod.GET, baseUrl, serviceName, null, responseType, uriVariables);
	}

	/** Invoked by Spring Retry after all GET attempts are exhausted; surfaces 503 to callers. */
	@Recover
	public <T> T recoverGet(OutboundApiException ex,
			String baseUrl, String serviceName, Class<T> responseType, Object... uriVariables) {
		logger.error("All retry attempts exhausted for {}: {}", serviceName, ex.getMessage());
		throw new OutboundApiException("Service " + serviceName + " unavailable after retries", 503);
	}

	/**
	 * Sends a DELETE request to the named downstream service. The response body (if any) is discarded.
	 * Routes to {@link #deleteRetryable} (via the Spring AOP proxy) when {@code retry-enabled=true}.
	 *
	 * @param baseUrl      base URL of the target service; {@code null} or blank defers to the configured path
	 * @param serviceName  key under {@code api-outbound.services.*}
	 * @param extraHeaders per-request headers added on top of the configured service headers (may be empty)
	 * @param uriVariables positional values substituted into {@code {placeholders}} in the resolved URL
	 * @throws OutboundApiException with the downstream HTTP status, or 502 if unreachable
	 */
	public void delete(String baseUrl, String serviceName, Map<String, String> extraHeaders, Object... uriVariables) {
		OutboundApiProperties.ServiceProperties api = outboundApiProperties.getService(serviceName);
		if (api.isRetryEnabled()) {
			RestApiClient proxy = self != null ? self : this;
			proxy.deleteRetryable(baseUrl, serviceName, extraHeaders, uriVariables);
			return;
		}
		executeWithHeaders(HttpMethod.DELETE, baseUrl, serviceName, null, Void.class, extraHeaders, uriVariables);
	}

	/** Spring Retry entry point for DELETE — must be {@code public} for AOP proxy to intercept. */
	@Retryable(
			retryFor = OutboundApiException.class,
			exceptionExpression = "statusCode >= 500",
			maxAttemptsExpression = "@restApiClient.resolveMaxAttempts(#p1)",
			backoff = @Backoff(delayExpression = "@restApiClient.resolveDelay(#p1)",
					multiplierExpression = "@restApiClient.resolveMultiplier(#p1)", random = true)
	)
	public void deleteRetryable(String baseUrl, String serviceName, Map<String, String> extraHeaders, Object... uriVariables) {
		executeWithHeaders(HttpMethod.DELETE, baseUrl, serviceName, null, Void.class, extraHeaders, uriVariables);
	}

	/** Invoked by Spring Retry after all DELETE attempts are exhausted; surfaces 503 to callers. */
	@Recover
	public void recoverDelete(OutboundApiException ex,
			String baseUrl, String serviceName, Map<String, String> extraHeaders, Object... uriVariables) {
		if (ex.getStatusCode() < 500) {
			throw ex;
		}
		logger.error("All retry attempts exhausted for {}: {}", serviceName, ex.getMessage());
		throw new OutboundApiException("Service " + serviceName + " unavailable after retries", 503);
	}

	/** Returns the max retry attempts for the service; falls back to 3 if not configured. */
	public int resolveMaxAttempts(String serviceName) {
		Integer svcMax = outboundApiProperties.getService(serviceName).getMaxRetries();
		// maxAttempts includes the initial call, so add 1 to the configured retry count
		return svcMax != null ? svcMax + 1 : 3;
	}

	/** Returns the retry delay (ms) for the service; falls back to 1000ms if not configured. */
	public long resolveDelay(String serviceName) {
		Long svcDelay = outboundApiProperties.getService(serviceName).getRetryDelay();
		return svcDelay != null ? svcDelay : 1000L;
	}

	/** Returns the retry backoff multiplier for the service; falls back to 2.0 if not configured. */
	public double resolveMultiplier(String serviceName) {
		Double svcMult = outboundApiProperties.getService(serviceName).getRetryMultiplier();
		return svcMult != null ? svcMult : 2.0;
	}

	/**
	 * Resolves the service config, builds the full URL, and delegates to {@link #doRequest}.
	 * Wraps unexpected exceptions in a 502 {@link OutboundApiException}.
	 */
	private <T> T execute(HttpMethod method, String baseUrl, String serviceName,
			Object requestBody, Class<T> responseType, Object... uriVariables) {
		return executeWithHeaders(method, baseUrl, serviceName, requestBody, responseType, Map.of(), uriVariables);
	}

	/** Same as {@link #execute} but adds per-request headers on top of the configured service headers. */
	private <T> T executeWithHeaders(HttpMethod method, String baseUrl, String serviceName,
			Object requestBody, Class<T> responseType, Map<String, String> extraHeaders, Object... uriVariables) {
		OutboundApiProperties.ServiceProperties api = outboundApiProperties.getService(serviceName);
		String url = resolveUrl(baseUrl, api.getPath());
		try {
			return doRequest(method, serviceName, url, api, requestBody, responseType,
					extraHeaders != null ? extraHeaders : Map.of(), uriVariables);
		} catch (OutboundApiException ex) {
			throw ex;
		} catch (Exception ex) {
			// a downstream HTTP error may arrive wrapped (e.g. inside a ResourceAccessException);
			// surface its real status rather than masking it as 502
			for (Throwable t = ex; t != null; t = t.getCause()) {
				if (t instanceof RestClientResponseException rre) {
					logger.error("Error response from {} (status {}): {}", url, rre.getStatusCode().value(), rre.getResponseBodyAsString());
					throw toOutboundException(rre);
				}
			}
			logger.error("Failed to invoke {}", url, ex);
			throw new OutboundApiException("External service invocation failed", ex, 502);
		}
	}

	/**
	 * Executes the HTTP request via the cached {@link RestClient}.
	 * The request body is omitted for methods that do not carry one (e.g. GET).
	 * Cache is keyed by serviceName so each unique service config gets its own RestClient.
	 */
	private <T> T doRequest(HttpMethod method, String serviceName, String url, OutboundApiProperties.ServiceProperties api,
			Object requestBody, Class<T> responseType, Map<String, String> extraHeaders, Object[] uriVariables) {
		try {
			var spec = clientCache.computeIfAbsent(serviceName, k -> buildRestClient(api))
					.method(method)
					.uri(url, uriVariables)
					.headers(h -> {
						if (!CollectionUtils.isEmpty(api.getHeaders())) api.getHeaders().forEach(h::set);
						extraHeaders.forEach(h::set);
						// A Content-Type without a body (e.g. DELETE) is rejected by the edge WAF
						if (requestBody == null) h.remove(HttpHeaders.CONTENT_TYPE);
					});
			var responseSpec = requestBody != null ? spec.body(requestBody).retrieve() : spec.retrieve();
			T response = responseSpec.body(responseType);
			logger.debug("Received response from {}", url);
			return response;
		} catch (RestClientResponseException ex) {
			// full response body is already logged at ERROR by OutboundApiLoggingInterceptor
			logger.warn("Downstream {} returned status {}", url, ex.getStatusCode().value());
			throw toOutboundException(ex);
		}
	}

	/**
	 * Combines {@code baseUrl} and {@code path} into a single URL, handling trailing/leading slashes.
	 * If either part is blank, the other is returned as-is.
	 */
	private String resolveUrl(String baseUrl, String path) {
		if (baseUrl == null || baseUrl.isBlank()) return path;
		if (path == null || path.isBlank()) return baseUrl;
		if (baseUrl.endsWith("/") && path.startsWith("/")) return baseUrl + path.substring(1);
		if (!baseUrl.endsWith("/") && !path.startsWith("/")) return baseUrl + "/" + path;
		return baseUrl + path;
	}

	/**
	 * Builds and configures a {@link RestClient} for the given service.
	 * Interceptors are added in the fixed order required by the coding standards:
	 * trace propagation → header forwarding → basic auth (if configured) → logging (always last).
	 */
	private RestClient buildRestClient(OutboundApiProperties.ServiceProperties api) {
		SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
		if (api.getConnectTimeout() != null) factory.setConnectTimeout(api.getConnectTimeout());
		if (api.getReadTimeout() != null) factory.setReadTimeout(api.getReadTimeout());

		RestClient.Builder builder = restClientBuilder.clone()
				.requestFactory(factory)
				.requestInterceptor(traceContextPropagationInterceptor);

		if (!api.getHeadersToPropagate().isEmpty()) {
			builder.requestInterceptor(new HeaderForwardingInterceptor(api.getHeadersToPropagate()));
		}

		// one-time diagnostic per service (no secret values logged)
		logger.info("Building RestClient: path={}, authType='{}', knownAuthTypes={}",
				api.getPath(), api.getAuthType(), outboundApiProperties.getAuthTypes().keySet());
		if (api.getAuthType() != null && !api.getAuthType().isBlank()) {
			OutboundApiProperties.AuthTypeProperties authProps = outboundApiProperties.getAuthTypes().get(api.getAuthType());

			// fail fast rather than silently sending an unauthenticated request
			if (authProps == null || authProps.getUsername() == null || authProps.getUsername().isBlank()
					|| authProps.getPassword() == null || authProps.getPassword().isBlank()) {
				logger.error("Auth type '{}' is configured but api-outbound.auth-types.{}.username/password are missing",
						api.getAuthType(), api.getAuthType());
				throw new IllegalStateException("Missing credentials for auth type: " + api.getAuthType());
			}
			builder.requestInterceptor(new BasicAuthInterceptor(authProps.getUsername(), authProps.getPassword()));
		}
		// logging last so all headers (including Authorization) are already set
		builder.requestInterceptor(new OutboundApiLoggingInterceptor(
				api.isLogRequest(), api.isLogResponse(),
				api.isLogReqPayload(), api.isLogResPayload()));
		return builder.build();
	}

	/** Converts a downstream HTTP error into an {@link OutboundApiException} carrying the raw body. */
	private static OutboundApiException toOutboundException(RestClientResponseException ex) {
		int status = ex.getStatusCode().value();
		String body = ex.getResponseBodyAsString();
		var headers = ex.getResponseHeaders();
		String contentType = headers != null && headers.getContentType() != null ? headers.getContentType().toString() : null;
		return new OutboundApiException("Downstream service returned " + status, status,
				body == null || body.isBlank() ? null : body, contentType);
	}
}

