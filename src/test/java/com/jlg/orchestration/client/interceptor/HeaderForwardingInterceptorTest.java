package com.jlg.orchestration.client.interceptor;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.io.IOException;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.client.ClientHttpRequestExecution;
import org.springframework.mock.http.client.MockClientHttpRequest;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

class HeaderForwardingInterceptorTest {

	private final HeaderForwardingInterceptor interceptor = new HeaderForwardingInterceptor("X-Customer-Number");
	private final ClientHttpRequestExecution execution = mock(ClientHttpRequestExecution.class);

	@AfterEach
	void clearContext() {
		RequestContextHolder.resetRequestAttributes();
	}

	@Test
	void forwardsHeaderFromInboundRequest() throws IOException {
		MockHttpServletRequest inbound = new MockHttpServletRequest();
		inbound.addHeader("X-Customer-Number", "CUST-123");
		RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(inbound));

		MockClientHttpRequest outbound = new MockClientHttpRequest(HttpMethod.POST, "/test");
		interceptor.intercept(outbound, new byte[0], execution);

		assertEquals("CUST-123", outbound.getHeaders().getFirst("X-Customer-Number"));
	}

	@Test
	void doesNotAddHeaderWhenNotPresentOnInboundRequest() throws IOException {
		RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(new MockHttpServletRequest()));

		MockClientHttpRequest outbound = new MockClientHttpRequest(HttpMethod.POST, "/test");
		interceptor.intercept(outbound, new byte[0], execution);

		assertNull(outbound.getHeaders().getFirst("X-Customer-Number"));
	}

	@Test
	void doesNotAddHeaderWhenNoRequestContextAvailable() throws IOException {
		// no RequestContextHolder set — e.g. background thread
		MockClientHttpRequest outbound = new MockClientHttpRequest(HttpMethod.POST, "/test");
		interceptor.intercept(outbound, new byte[0], execution);

		assertNull(outbound.getHeaders().getFirst("X-Customer-Number"));
	}

	@Test
	void doesNotAddHeaderWhenValueIsBlank() throws IOException {
		MockHttpServletRequest inbound = new MockHttpServletRequest();
		inbound.addHeader("X-Customer-Number", "   ");
		RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(inbound));

		MockClientHttpRequest outbound = new MockClientHttpRequest(HttpMethod.POST, "/test");
		interceptor.intercept(outbound, new byte[0], execution);

		assertNull(outbound.getHeaders().getFirst("X-Customer-Number"));
	}

	@Test
	void forwardsMultipleConfiguredHeaders() throws IOException {
		HeaderForwardingInterceptor multi = new HeaderForwardingInterceptor("X-Customer-Number", "X-Tenant-Id");
		MockHttpServletRequest inbound = new MockHttpServletRequest();
		inbound.addHeader("X-Customer-Number", "CUST-1");
		inbound.addHeader("X-Tenant-Id", "TENANT-A");
		RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(inbound));

		MockClientHttpRequest outbound = new MockClientHttpRequest(HttpMethod.POST, "/test");
		multi.intercept(outbound, new byte[0], execution);

		assertEquals("CUST-1", outbound.getHeaders().getFirst("X-Customer-Number"));
		assertEquals("TENANT-A", outbound.getHeaders().getFirst("X-Tenant-Id"));
	}
}
