package com.jlg.orchestration.client.interceptor;

import java.io.IOException;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.http.HttpRequest;
import org.springframework.http.client.ClientHttpRequestExecution;
import org.springframework.http.client.ClientHttpRequestInterceptor;
import org.springframework.http.client.ClientHttpResponse;
import org.springframework.stereotype.Component;

import com.jlg.orchestration.filter.TraceContextFilter;

/**
 * Propagates {@code jlg-trace-id} and {@code ole-session-id} from the MDC
 * to every outbound {@link org.springframework.web.client.RestClient} request.
 * Headers are only added when the corresponding MDC value is present, so calls
 * made outside a servlet context (e.g. scheduled tasks) are unaffected.
 */
@Component
public class TraceContextPropagationInterceptor implements ClientHttpRequestInterceptor {

	private static final Logger log = LoggerFactory.getLogger(TraceContextPropagationInterceptor.class);

	/**
	 * Copies {@code jlg-trace-id} and {@code ole-session-id} from the MDC onto the
	 * outbound request headers, then delegates to the next interceptor in the chain.
	 * Headers are omitted when the MDC values are absent (e.g. outside a servlet context).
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
		String traceId = MDC.get(TraceContextFilter.TRACE_ID_HEADER);
		String sessionId = MDC.get(TraceContextFilter.SESSION_ID_HEADER);
		if (traceId != null) {
			request.getHeaders().set(TraceContextFilter.TRACE_ID_HEADER, traceId);
			log.trace("Propagated {} to outbound request: {}", TraceContextFilter.TRACE_ID_HEADER, traceId);
		} else {
			log.trace("No {} in MDC — header not forwarded for {} {}", TraceContextFilter.TRACE_ID_HEADER, request.getMethod(), request.getURI());
		}
		if (sessionId != null) {
			request.getHeaders().set(TraceContextFilter.SESSION_ID_HEADER, sessionId);
			log.trace("Propagated {} to outbound request: {}", TraceContextFilter.SESSION_ID_HEADER, sessionId);
		} else {
			log.trace("No {} in MDC — header not forwarded for {} {}", TraceContextFilter.SESSION_ID_HEADER, request.getMethod(), request.getURI());
		}
		return execution.execute(request, body);
	}
}
