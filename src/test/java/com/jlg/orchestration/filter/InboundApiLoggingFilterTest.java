package com.jlg.orchestration.filter;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;

class InboundApiLoggingFilterTest {

	private static InboundApiProperties defaultProps() {
		InboundApiProperties props = new InboundApiProperties();
		InboundApiProperties.LoggingProperties defaults = new InboundApiProperties.LoggingProperties();
		props.getServices().put("defaults", defaults);
		return props;
	}

	private final InboundApiLoggingFilter filter = new InboundApiLoggingFilter(defaultProps());

	@Test
	void responseBodyIsCopiedToResponseAfterFilter() throws ServletException, IOException {
		MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/orders");
		request.setContent("{\"cartTotal\":100}".getBytes(StandardCharsets.UTF_8));
		request.setContentType("application/json");

		MockHttpServletResponse response = new MockHttpServletResponse();
		MockFilterChain chain = new MockFilterChain() {
			@Override
			public void doFilter(jakarta.servlet.ServletRequest req, jakarta.servlet.ServletResponse res)
					throws IOException, ServletException {
				res.getWriter().write("{\"status\":\"ok\"}");
			}
		};

		filter.doFilter(request, response, chain);

		assertEquals("{\"status\":\"ok\"}", response.getContentAsString());
	}

	@Test
	void filterCompletesWithNoBodyOnGetRequest() throws ServletException, IOException {
		MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/orders");
		request.setQueryString("page=1");

		assertDoesNotThrow(() -> filter.doFilter(request, new MockHttpServletResponse(), new MockFilterChain()));
	}

	@Test
	void filterHandlesEmptyResponseBody() throws ServletException, IOException {
		MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/orders");
		request.setContent("{}".getBytes(StandardCharsets.UTF_8));

		MockHttpServletResponse response = new MockHttpServletResponse();
		filter.doFilter(request, response, new MockFilterChain());

		// no exception, response committed without body
		assertEquals(0, response.getContentLength());
	}

	// --- ReplayableBodyRequestWrapper ---

	@Test
	void replayableWrapper_bodyCanBeReadMultipleTimes() throws ServletException, IOException {
		MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/test");
		request.setContent("hello".getBytes(StandardCharsets.UTF_8));
		AtomicReference<String> first = new AtomicReference<>();
		AtomicReference<String> second = new AtomicReference<>();

		filter.doFilter(request, new MockHttpServletResponse(), new MockFilterChain() {
			@Override
			public void doFilter(ServletRequest req, ServletResponse res) throws IOException, ServletException {
				first.set(new String(req.getInputStream().readAllBytes(), StandardCharsets.UTF_8));
				second.set(new String(req.getInputStream().readAllBytes(), StandardCharsets.UTF_8));
			}
		});

		assertEquals("hello", first.get());
		assertEquals("hello", second.get());
	}

	@Test
	void replayableWrapper_getReaderReturnsBodyAsText() throws ServletException, IOException {
		MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/test");
		request.setContent("hello".getBytes(StandardCharsets.UTF_8));
		request.setCharacterEncoding("UTF-8");
		AtomicReference<String> line = new AtomicReference<>();

		filter.doFilter(request, new MockHttpServletResponse(), new MockFilterChain() {
			@Override
			public void doFilter(ServletRequest req, ServletResponse res) throws IOException, ServletException {
				line.set(req.getReader().readLine());
			}
		});

		assertEquals("hello", line.get());
	}

	@Test
	void replayableWrapper_isFinishedTrueAfterBodyConsumed() throws ServletException, IOException {
		MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/test");
		request.setContent("data".getBytes(StandardCharsets.UTF_8));
		AtomicBoolean finished = new AtomicBoolean();

		filter.doFilter(request, new MockHttpServletResponse(), new MockFilterChain() {
			@Override
			public void doFilter(ServletRequest req, ServletResponse res) throws IOException, ServletException {
				var stream = req.getInputStream();
				stream.readAllBytes();
				finished.set(stream.isFinished());
			}
		});

		assertTrue(finished.get());
	}

	@Test
	void replayableWrapper_isReadyAlwaysTrue() throws ServletException, IOException {
		MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/test");
		AtomicBoolean ready = new AtomicBoolean();

		filter.doFilter(request, new MockHttpServletResponse(), new MockFilterChain() {
			@Override
			public void doFilter(ServletRequest req, ServletResponse res) throws IOException, ServletException {
				ready.set(req.getInputStream().isReady());
			}
		});

		assertTrue(ready.get());
	}

	@Test
	void replayableWrapper_setReadListenerThrowsUnsupportedOperation() throws ServletException, IOException {
		MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/test");

		filter.doFilter(request, new MockHttpServletResponse(), new MockFilterChain() {
			@Override
			public void doFilter(ServletRequest req, ServletResponse res) throws IOException, ServletException {
				assertThrows(UnsupportedOperationException.class,
						() -> req.getInputStream().setReadListener(null));
			}
		});
	}
}
