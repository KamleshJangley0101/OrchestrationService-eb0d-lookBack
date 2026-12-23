package com.jlg.orchestration.filter;

import java.io.IOException;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * Servlet filter that seeds the MDC with {@code jlg-trace-id} and {@code ole-session-id}
 * for every inbound request. A trace-id is generated when the header is absent.
 * Both values are cleared from the MDC after the request completes.
 * The resolved trace-id is echoed on the response so callers can correlate log entries.
 */
@Component
// Runs before Spring Security (order -100) so 401/403 responses written by Security also
// carry jlg-trace-id, and Security's own log lines include the trace-id in the MDC.
@Order(Ordered.HIGHEST_PRECEDENCE)
public class TraceContextFilter extends OncePerRequestFilter {

	private static final Logger log = LoggerFactory.getLogger(TraceContextFilter.class);

	/** Inbound/outbound header and MDC key for the per-request trace identifier. */
	public static final String TRACE_ID_HEADER = "jlg-trace-id";
	/** Inbound/outbound header and MDC key for the caller's session identifier. */
	public static final String SESSION_ID_HEADER = "ole-session-id";

	private final InboundApiProperties inboundApiProperties;

	/** @param inboundApiProperties per-path logging flags resolved from {@code api-inbound.services.*} */
	public TraceContextFilter(InboundApiProperties inboundApiProperties) {
		this.inboundApiProperties = inboundApiProperties;
	}

	/**
	 * Seeds MDC with trace and session identifiers, delegates to the filter chain,
	 * then removes both keys in a {@code finally} block to prevent MDC leakage across threads.
	 * The resolved {@code jlg-trace-id} is echoed on the response header for caller correlation.
	 * Trace/session DEBUG lines are suppressed for paths whose {@code log-request} flag is false.
	 *
	 * @param request     inbound request; headers are read for trace/session values
	 * @param response    outbound response; trace-id is written as a response header
	 * @param filterChain remaining filter chain
	 * @throws ServletException if the chain throws a servlet error
	 * @throws IOException      if an I/O error occurs in the chain
	 */
	@Override
	protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
			FilterChain filterChain) throws ServletException, IOException {

		boolean logEnabled = inboundApiProperties
				.resolve(request.getRequestURI(), request.getMethod())
				.isLogRequest();

		String traceId = request.getHeader(TRACE_ID_HEADER);
		if (traceId == null || traceId.isBlank()) {
			traceId = UUID.randomUUID().toString();
			if (logEnabled) {
				log.debug("Generated new trace-id: {}", traceId);
			}
		} else if (logEnabled) {
			log.debug("Propagating existing trace-id: {}", traceId);
		}
		String sessionId = request.getHeader(SESSION_ID_HEADER);

		MDC.put(TRACE_ID_HEADER, traceId);
		if (sessionId != null && !sessionId.isBlank()) {
			MDC.put(SESSION_ID_HEADER, sessionId);
			if (logEnabled) {
				log.debug("Propagating session-id: {}", sessionId);
			}
		}
		response.setHeader(TRACE_ID_HEADER, traceId);

		try {
			filterChain.doFilter(request, response);
		} finally {
			MDC.remove(TRACE_ID_HEADER);
			MDC.remove(SESSION_ID_HEADER);
		}
	}
}
