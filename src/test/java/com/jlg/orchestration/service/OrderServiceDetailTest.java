package com.jlg.orchestration.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.server.ResponseStatusException;

import com.jlg.orchestration.client.RestApiClient;
import com.jlg.orchestration.dto.outbound.orderDetail.OrderDetailResponse;
import com.jlg.orchestration.dto.outbound.orderDetail.OrderDetailSamples;
import com.jlg.orchestration.exception.OutboundApiException;

@ExtendWith(MockitoExtension.class)
class OrderServiceDetailTest {

	@Mock RestApiClient apiClient;

	OrderService orderService;

	private static final String BASE_URL = "http://ole-apis.example.com";

	@BeforeEach
	void setUp() {
		orderService = new OrderService(apiClient, BASE_URL);
	}

	// Checks that the service calls the "order-detail" OLE service with the base URL,
	// passing the order ID and customer number as the two query parameter values.
	@Test
	void getOrderDetail_callsOrderDetailEndpointWithOrderAndCustomerNumber() {
		doReturn(OrderDetailSamples.oleSample())
				.when(apiClient).get(any(), any(), any(), any(), any());

		orderService.getOrderDetail("e22619760", "1001001");

		verify(apiClient).get(eq(BASE_URL), eq("order-detail"), eq(OrderDetailResponse.class),
				eq("e22619760"), eq("1001001"));
	}

	// Checks that the OLE response is mapped into the client shape before it's returned.
	@Test
	void getOrderDetail_returnsClientMappedResponse() {
		doReturn(OrderDetailSamples.oleSample())
				.when(apiClient).get(any(), any(), any(), any(), any());

		var response = orderService.getOrderDetail("e22619760", "1001001");

		assertNotNull(response);
		assertEquals("e22619760", response.orderId());
		assertEquals("2026-09-28T00:00:00-05:00", response.orderDate());
		assertEquals("P", response.primaryFreightBillingMethod());
		assertEquals(1, response.itemDetails().size());
		assertEquals("77541", response.shippingAddress().zipCode());
	}

	// Checks that an OLE 404 is replaced with a 404 ResponseStatusException carrying "Order not found",
	// keeping the original OLE exception as the cause.
	@Test
	void getOrderDetail_ole404_throwsOrderNotFound() {
		var oleNotFound = new OutboundApiException("Downstream service returned 404", 404);
		doThrow(oleNotFound).when(apiClient).get(any(), any(), any(), any(), any());

		ResponseStatusException ex = assertThrows(ResponseStatusException.class,
				() -> orderService.getOrderDetail("e22619760", "1001001"));

		assertEquals(404, ex.getStatusCode().value());
		assertEquals("Order not found", ex.getReason());
		assertSame(oleNotFound, ex.getCause());
	}

	// Checks that any other OLE failure (here 500) is passed up unchanged, keeping its status.
	@Test
	void getOrderDetail_otherOleErrors_propagateUnchanged() {
		var oleError = new OutboundApiException("Downstream service returned 500", 500);
		doThrow(oleError).when(apiClient).get(any(), any(), any(), any(), any());

		OutboundApiException ex = assertThrows(OutboundApiException.class,
				() -> orderService.getOrderDetail("e22619760", "1001001"));

		assertSame(oleError, ex);
		assertEquals(500, ex.getStatusCode());
	}
}
