package com.jlg.orchestration.exception;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import org.junit.jupiter.api.Test;

class OutboundApiExceptionTest {

	@Test
	void constructor_withMessageAndCause_storesMessageAndCause() {
		RuntimeException cause = new RuntimeException("root cause");

		OutboundApiException ex = new OutboundApiException("wrapper", cause);

		assertEquals("wrapper", ex.getMessage());
		assertSame(cause, ex.getCause());
		assertEquals(0, ex.getStatusCode());
	}

	@Test
	void setStatusCode_updatesStatusCode() {
		OutboundApiException ex = new OutboundApiException("error");
		ex.setStatusCode(422);
		assertEquals(422, ex.getStatusCode());
	}
}
