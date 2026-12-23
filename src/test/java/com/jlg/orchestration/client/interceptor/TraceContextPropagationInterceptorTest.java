package com.jlg.orchestration.client.interceptor;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.Mockito.mock;

import java.io.IOException;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;
import org.springframework.http.HttpMethod;
import org.springframework.http.client.ClientHttpRequestExecution;
import org.springframework.mock.http.client.MockClientHttpRequest;

import com.jlg.orchestration.filter.TraceContextFilter;

class TraceContextPropagationInterceptorTest {

	private final TraceContextPropagationInterceptor interceptor = new TraceContextPropagationInterceptor();
	private final ClientHttpRequestExecution execution = mock(ClientHttpRequestExecution.class);

	@AfterEach
	void clearMdc() {
		MDC.remove(TraceContextFilter.TRACE_ID_HEADER);
		MDC.remove(TraceContextFilter.SESSION_ID_HEADER);
	}

	@Test
	void propagatesTraceAndSessionIdsFromMdc() throws IOException {
		MDC.put(TraceContextFilter.TRACE_ID_HEADER, "trace-abc");
		MDC.put(TraceContextFilter.SESSION_ID_HEADER, "session-xyz");

		MockClientHttpRequest outbound = new MockClientHttpRequest(HttpMethod.POST, "/test");
		interceptor.intercept(outbound, new byte[0], execution);

		assertEquals("trace-abc", outbound.getHeaders().getFirst(TraceContextFilter.TRACE_ID_HEADER));
		assertEquals("session-xyz", outbound.getHeaders().getFirst(TraceContextFilter.SESSION_ID_HEADER));
	}

	@Test
	void doesNotAddHeadersWhenMdcIsEmpty() throws IOException {
		MockClientHttpRequest outbound = new MockClientHttpRequest(HttpMethod.POST, "/test");
		interceptor.intercept(outbound, new byte[0], execution);

		assertNull(outbound.getHeaders().getFirst(TraceContextFilter.TRACE_ID_HEADER));
		assertNull(outbound.getHeaders().getFirst(TraceContextFilter.SESSION_ID_HEADER));
	}

	@Test
	void propagatesOnlyTraceIdWhenSessionIdAbsentFromMdc() throws IOException {
		MDC.put(TraceContextFilter.TRACE_ID_HEADER, "trace-only");

		MockClientHttpRequest outbound = new MockClientHttpRequest(HttpMethod.POST, "/test");
		interceptor.intercept(outbound, new byte[0], execution);

		assertEquals("trace-only", outbound.getHeaders().getFirst(TraceContextFilter.TRACE_ID_HEADER));
		assertNull(outbound.getHeaders().getFirst(TraceContextFilter.SESSION_ID_HEADER));
	}
}
