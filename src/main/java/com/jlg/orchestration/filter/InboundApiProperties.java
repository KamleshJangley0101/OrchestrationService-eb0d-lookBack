package com.jlg.orchestration.filter;

import java.util.HashMap;
import java.util.Map;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.http.HttpMethod;
import org.springframework.http.server.PathContainer;
import org.springframework.web.util.pattern.PathPatternParser;

/**
 * Reads {@code api-inbound.services.defaults.*} as fallback values and
 * {@code api-inbound.services.{name}.*} for per-path overrides.
 * Path matching uses Spring's {@link PathPatternParser}, which supports Ant wildcards
 * ({@code *}, {@code **}, {@code ?}) as well as URI template variables ({@code {name}}).
 */
@ConfigurationProperties(prefix = "api-inbound")
public class InboundApiProperties {

	private static final String DEFAULTS_KEY = "defaults";
	private static final PathPatternParser PARSER = new PathPatternParser();

	private Map<String, LoggingProperties> services = new HashMap<>();

	// Spring populates this map via the getter
	public Map<String, LoggingProperties> getServices() { return services; }

	/**
	 * Returns logging properties for the given request URI and HTTP method, merging the first
	 * matching service entry over defaults. A service entry matches when its path pattern matches
	 * the URI and either no method is configured or the configured method equals the request method.
	 * Falls back to defaults when no entry matches, and to all-true when defaults is absent.
	 */
	public LoggingProperties resolve(String requestUri, String httpMethod) {
		LoggingProperties defaults = services.getOrDefault(DEFAULTS_KEY, new LoggingProperties());
		return services.entrySet().stream()
				.filter(e -> !DEFAULTS_KEY.equals(e.getKey()))
				.filter(e -> e.getValue().getPath() != null
						&& PARSER.parse(e.getValue().getPath())
								.matches(PathContainer.parsePath(requestUri)))
				.filter(e -> e.getValue().getMethod() == null
						|| e.getValue().getMethod().matches(httpMethod))
				.findFirst()
				.map(e -> merge(e.getValue(), defaults))
				.orElse(defaults);
	}

	private static LoggingProperties merge(LoggingProperties service, LoggingProperties defaults) {
		LoggingProperties merged = new LoggingProperties();
		merged.setPath(service.getPath());
		merged.setLogRequest(service.getLogRequest() != null ? service.getLogRequest() : defaults.getLogRequest());
		merged.setLogResponse(service.getLogResponse() != null ? service.getLogResponse() : defaults.getLogResponse());
		merged.setLogReqPayload(service.getLogReqPayload() != null ? service.getLogReqPayload() : defaults.getLogReqPayload());
		merged.setLogResPayload(service.getLogResPayload() != null ? service.getLogResPayload() : defaults.getLogResPayload());
		return merged;
	}

	/** Per-path logging flags. All flags default to {@code true} when absent. */
	public static class LoggingProperties {
		/** Path pattern matched against the request URI; unused for the {@code defaults} entry. */
		private String path;
		/** Optional HTTP method filter; {@code null} matches any method. */
		private HttpMethod method;
		// null means inherit from defaults; effective default is true
		private Boolean logRequest;
		private Boolean logResponse;
		private Boolean logReqPayload;
		private Boolean logResPayload;

		public String getPath() { return path; }
		public void setPath(String path) { this.path = path; }

		public HttpMethod getMethod() { return method; }
		public void setMethod(HttpMethod method) { this.method = method; }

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
}
