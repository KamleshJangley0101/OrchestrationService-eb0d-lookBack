package com.jlg.orchestration.filter;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;

import org.junit.jupiter.api.Test;
import org.slf4j.MDC;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import jakarta.servlet.ServletException;

class TraceContextFilterTest {

	private final TraceContextFilter filter = new TraceContextFilter(new InboundApiProperties());

	@Test
	void populatesMdcWithInboundTraceAndSessionIds() throws ServletException, IOException {
		MockHttpServletRequest request = new MockHttpServletRequest();
		request.addHeader(TraceContextFilter.TRACE_ID_HEADER, "trace-abc");
		request.addHeader(TraceContextFilter.SESSION_ID_HEADER, "session-xyz");

		filter.doFilter(request, new MockHttpServletResponse(), new MockFilterChain());

		// MDC is cleared after the request, so we capture inside the chain
		MockFilterChain capturingChain = new MockFilterChain() {
			@Override
			public void doFilter(jakarta.servlet.ServletRequest req, jakarta.servlet.ServletResponse res)
					throws IOException, ServletException {
				assertEquals("trace-abc", MDC.get(TraceContextFilter.TRACE_ID_HEADER));
				assertEquals("session-xyz", MDC.get(TraceContextFilter.SESSION_ID_HEADER));
			}
		};
		filter.doFilter(request, new MockHttpServletResponse(), capturingChain);
	}

	@Test
	void generatesTraceIdWhenHeaderAbsent() throws ServletException, IOException {
		MockHttpServletRequest request = new MockHttpServletRequest();
		MockHttpServletResponse response = new MockHttpServletResponse();

		MockFilterChain capturingChain = new MockFilterChain() {
			@Override
			public void doFilter(jakarta.servlet.ServletRequest req, jakarta.servlet.ServletResponse res)
					throws IOException, ServletException {
				assertNotNull(MDC.get(TraceContextFilter.TRACE_ID_HEADER));
			}
		};
		filter.doFilter(request, response, capturingChain);
		// generated trace-id echoed on response
		assertNotNull(response.getHeader(TraceContextFilter.TRACE_ID_HEADER));
	}

	@Test
	void echoesTraceIdOnResponse() throws ServletException, IOException {
		MockHttpServletRequest request = new MockHttpServletRequest();
		request.addHeader(TraceContextFilter.TRACE_ID_HEADER, "trace-123");
		MockHttpServletResponse response = new MockHttpServletResponse();

		filter.doFilter(request, response, new MockFilterChain());

		assertEquals("trace-123", response.getHeader(TraceContextFilter.TRACE_ID_HEADER));
	}

	// Checks that the generated trace-id returned to the client is the same one used in the logs (MDC).
	@Test
	void generatedTraceIdOnResponseMatchesLoggedTraceId() throws ServletException, IOException {
		MockHttpServletRequest request = new MockHttpServletRequest();
		MockHttpServletResponse response = new MockHttpServletResponse();
		String[] loggedTraceId = new String[1];

		filter.doFilter(request, response, new MockFilterChain() {
			@Override
			public void doFilter(jakarta.servlet.ServletRequest req, jakarta.servlet.ServletResponse res) {
				loggedTraceId[0] = MDC.get(TraceContextFilter.TRACE_ID_HEADER);
			}
		});

		assertNotNull(loggedTraceId[0]);
		assertEquals(loggedTraceId[0], response.getHeader(TraceContextFilter.TRACE_ID_HEADER));
	}

	// Checks that a request rejected further down the chain (e.g. a 401 written by Spring Security)
	// still returns the trace-id, because the header is set before the chain runs.
	@Test
	void traceIdIsReturnedWhenChainRejectsRequest() throws ServletException, IOException {
		MockHttpServletRequest request = new MockHttpServletRequest();
		MockHttpServletResponse response = new MockHttpServletResponse();

		filter.doFilter(request, response, new MockFilterChain() {
			@Override
			public void doFilter(jakarta.servlet.ServletRequest req, jakarta.servlet.ServletResponse res)
					throws IOException {
				((jakarta.servlet.http.HttpServletResponse) res).sendError(401);
			}
		});

		assertEquals(401, response.getStatus());
		assertNotNull(response.getHeader(TraceContextFilter.TRACE_ID_HEADER));
	}

	// Checks the filter runs before Spring Security's filter chain (order -100), so responses
	// that Security rejects (401/403) also carry the trace-id.
	@Test
	void runsBeforeSpringSecurity() {
		int order = TraceContextFilter.class.getAnnotation(org.springframework.core.annotation.Order.class).value();
		assertTrue(order < org.springframework.boot.autoconfigure.security.SecurityProperties.DEFAULT_FILTER_ORDER);
	}
	@Test
	void doesNotSetSessionIdMdcWhenHeaderAbsent() throws ServletException, IOException {
		MockHttpServletRequest request = new MockHttpServletRequest();
		request.addHeader(TraceContextFilter.TRACE_ID_HEADER, "trace-abc");

		MockFilterChain capturingChain = new MockFilterChain() {
			@Override
			public void doFilter(jakarta.servlet.ServletRequest req, jakarta.servlet.ServletResponse res)
					throws IOException, ServletException {
				assertNull(MDC.get(TraceContextFilter.SESSION_ID_HEADER));
			}
		};
		filter.doFilter(request, new MockHttpServletResponse(), capturingChain);
	}

	@Test
	void clearsMdcAfterRequest() throws ServletException, IOException {
		MockHttpServletRequest request = new MockHttpServletRequest();
		request.addHeader(TraceContextFilter.TRACE_ID_HEADER, "trace-abc");
		request.addHeader(TraceContextFilter.SESSION_ID_HEADER, "session-xyz");

		filter.doFilter(request, new MockHttpServletResponse(), new MockFilterChain());

		assertNull(MDC.get(TraceContextFilter.TRACE_ID_HEADER));
		assertNull(MDC.get(TraceContextFilter.SESSION_ID_HEADER));
	}
}
