package com.jlg.orchestration.client;

import java.time.Duration;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import com.jlg.orchestration.client.interceptor.BasicAuthInterceptor;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Reads {@code api-outbound.services.defaults.*} as fallback values, {@code api-outbound.services.{name}.*} as
 * per-service overrides, and {@code api-outbound.auth-types.{type}.*} for named credential sets.
 */
@ConfigurationProperties(prefix = "api-outbound")
public class OutboundApiProperties {

	private static final String DEFAULTS_KEY = "defaults";

	private Map<String, ServiceProperties> services = new HashMap<>();
	private Map<String, AuthTypeProperties> authTypes = new HashMap<>();

	// Spring populates this map via the getter; use getService(name) to access values
	public Map<String, ServiceProperties> getServices() { return services; }

	/** Keyed by auth-type name (e.g. {@code ole}); used by {@link BasicAuthInterceptor}. */
	public Map<String, AuthTypeProperties> getAuthTypes() { return authTypes; }

	/**
	 * Returns the merged configuration for the named service, falling back to
	 * {@code api-outbound.services.defaults.*} for any fields not explicitly set.
	 *
	 * @param serviceName logical service name (key under {@code api-outbound.services.*})
	 * @return merged {@link ServiceProperties} with defaults applied
	 * @throws IllegalArgumentException if no configuration entry exists for {@code serviceName}
	 */
	public ServiceProperties getService(String serviceName) {
		ServiceProperties service = services.get(serviceName);
		if (service == null) {
			throw new IllegalArgumentException("Missing API configuration for service: " + serviceName);
		}
		ServiceProperties defaults = services.getOrDefault(DEFAULTS_KEY, new ServiceProperties());
		return merge(service, defaults);
	}

	private ServiceProperties merge(ServiceProperties service, ServiceProperties defaults) {
		ServiceProperties merged = new ServiceProperties();
		merged.setPath(service.getPath() != null ? service.getPath() : defaults.getPath());
		merged.setConnectTimeout(service.getConnectTimeout() != null ? service.getConnectTimeout() : defaults.getConnectTimeout());
		merged.setReadTimeout(service.getReadTimeout() != null ? service.getReadTimeout() : defaults.getReadTimeout());
		merged.setMaxRetries(service.getMaxRetries() != null ? service.getMaxRetries() : defaults.getMaxRetries());
		merged.setRetryDelay(service.getRetryDelay() != null ? service.getRetryDelay() : defaults.getRetryDelay());
		merged.setRetryMultiplier(service.getRetryMultiplier() != null ? service.getRetryMultiplier() : defaults.getRetryMultiplier());
		merged.setRetryEnabled(service.getRetryEnabled() != null ? service.getRetryEnabled() : defaults.getRetryEnabled());
		merged.setAuthType(service.getAuthType() != null ? service.getAuthType() : defaults.getAuthType());
		Map<String, String> headers = new HashMap<>(defaults.getHeaders() != null ? defaults.getHeaders() : Map.of());
		if (service.getHeaders() != null) headers.putAll(service.getHeaders());
		merged.setHeaders(headers);
		List<String> propagate = Stream
				.concat(defaults.getHeadersToPropagate().stream(), service.getHeadersToPropagate().stream())
				.distinct()
				.collect(Collectors.toList());
		merged.setHeadersToPropagate(propagate);
		merged.setLogRequest(service.getLogRequest() != null ? service.getLogRequest() : defaults.getLogRequest());
		merged.setLogResponse(service.getLogResponse() != null ? service.getLogResponse() : defaults.getLogResponse());
		merged.setLogReqPayload(service.getLogReqPayload() != null ? service.getLogReqPayload() : defaults.getLogReqPayload());
		merged.setLogResPayload(service.getLogResPayload() != null ? service.getLogResPayload() : defaults.getLogResPayload());
		return merged;
	}

	/**
	 * Per-service HTTP client settings. All fields are optional; any field left
	 * {@code null} is filled from the {@code defaults} entry when resolved via
	 * {@link OutboundApiProperties#getService}.
	 */
	public static class ServiceProperties {
		private String path;
		private Duration connectTimeout;
		private Duration readTimeout;
		private Integer maxRetries;
		private Long retryDelay;
		private Double retryMultiplier;
		/** When false, calls to this service bypass retry logic. Defaults to {@code true}. */
		private Boolean retryEnabled;
		/** Key into {@code api-outbound.auth-types.*}; {@code null} means no auth. */
		private String authType;
		private Map<String, String> headers = new HashMap<>();
		/** Inbound request headers to copy onto outbound calls for this service. */
		private List<String> headersToPropagate = new ArrayList<>();
		// null means inherit from defaults; effective default is true for all
		private Boolean logRequest;
		private Boolean logResponse;
		private Boolean logReqPayload;
		private Boolean logResPayload;

		public String getPath() { return path; }
		public void setPath(String path) { this.path = path; }

		public Duration getConnectTimeout() { return connectTimeout; }
		public void setConnectTimeout(Duration connectTimeout) { this.connectTimeout = connectTimeout; }

		public Duration getReadTimeout() { return readTimeout; }
		public void setReadTimeout(Duration readTimeout) { this.readTimeout = readTimeout; }

		public Integer getMaxRetries() { return maxRetries; }
		public void setMaxRetries(Integer maxRetries) { this.maxRetries = maxRetries; }

		public Long getRetryDelay() { return retryDelay; }
		public void setRetryDelay(Long retryDelay) { this.retryDelay = retryDelay; }

		public Double getRetryMultiplier() { return retryMultiplier; }
		public void setRetryMultiplier(Double retryMultiplier) { this.retryMultiplier = retryMultiplier; }

		public Boolean getRetryEnabled() { return retryEnabled; }
		public void setRetryEnabled(Boolean retryEnabled) { this.retryEnabled = retryEnabled; }
		public boolean isRetryEnabled() { return retryEnabled == null || retryEnabled; }

		public String getAuthType() { return authType; }
		public void setAuthType(String authType) { this.authType = authType; }

		public Map<String, String> getHeaders() { return headers; }
		public void setHeaders(Map<String, String> headers) { this.headers = headers; }

		public List<String> getHeadersToPropagate() { return headersToPropagate; }
		public void setHeadersToPropagate(List<String> headersToPropagate) { this.headersToPropagate = headersToPropagate; }

		public Boolean getLogRequest() { return logRequest; }
		public void setLogRequest(Boolean logRequest) { this.logRequest = logRequest; }
		public boolean isLogRequest() { return logRequest == null || logRequest; }

		public Boolean getLogResponse() { return logResponse; }
		public void setLogResponse(Boolean logResponse) { this.logResponse = logResponse; }
		public boolean isLogResponse() { return logResponse == null || logResponse; }

		public Boolean getLogReqPayload() { return logReqPayload; }
		public void setLogReqPayload(Boolean logReqPayload) { this.logReqPayload = logReqPayload; }
		public boolean isLogReqPayload() { return logReqPayload == null || logReqPayload; }

		public Boolean getLogResPayload() { return logResPayload; }
		public void setLogResPayload(Boolean logResPayload) { this.logResPayload = logResPayload; }
		public boolean isLogResPayload() { return logResPayload == null || logResPayload; }
	}

	/** Credentials for a named auth type, bound from {@code api-outbound.auth-types.<name>.*}. */
	public static class AuthTypeProperties {
		private String username;
		private String password;

		public String getUsername() { return username; }
		public void setUsername(String username) { this.username = username; }

		public String getPassword() { return password; }
		public void setPassword(String password) { this.password = password; }
	}
}