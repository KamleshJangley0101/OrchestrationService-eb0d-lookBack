package com.jlg.orchestration.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;

import java.math.BigDecimal;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.jlg.orchestration.client.RestApiClient;
import com.jlg.orchestration.dto.inbound.orderSubmit.OrderSubmitRequest;
import com.jlg.orchestration.dto.outbound.orderSubmit.OrderSubmitResponse;
import com.jlg.orchestration.exception.OutboundApiException;

@ExtendWith(MockitoExtension.class)
class OrderServiceSubmitTest {

	@Mock RestApiClient apiClient;

	OrderService orderService;

	private static final String BASE_URL = "http://ole-apis.example.com";

	@BeforeEach
	void setUp() {
		orderService = new OrderService(apiClient, BASE_URL);
	}

	static OrderSubmitRequest validRequest() {
		var item = new OrderSubmitRequest.ItemDetail(
				1, "ITEM-1001", 2, "WH-01",
				new BigDecimal("14.25"), new BigDecimal("0.0825"),
				new BigDecimal("125.00"), new BigDecimal("150.00"), new BigDecimal("250.00"),
				new BigDecimal("50.00"), new BigDecimal("4.13"),
				List.of("CMP-0001", "CMP-0002"),
				List.of(new OrderSubmitRequest.UserAction("CAMPAIGN", "accepted")));
		var freight = new OrderSubmitRequest.FreightQuote(
				new BigDecimal("12.50"), new BigDecimal("85.00"), false);
		return new OrderSubmitRequest(
				"customer@example.com", "STANDARD", "2026-09-18",
				"CUSTOMER-REFERENCE-123", "STORE-01", "customer-user",
				"WH-01", "ST-9001", "PO-100045", "Deliver during receiving hours",
				"PREPAID", "GROUND", "", "DAP", "Dallas", "", "STANDARD",
				"", "", "", "", "", "", "",
				"Receiving Contact", "555-019-2834", "Deliver to dock 3",
				freight, List.of(item));
	}

	@Test
	void submitOrder_sendsRequestToOrderSubmitEndpoint() {
		doReturn(new OrderSubmitResponse(null, null, null, null))
				.when(apiClient).post(any(), any(), any(), any());

		orderService.submitOrder(validRequest(), "CUST-001");

		verify(apiClient).post(eq(BASE_URL), eq("order-submit"), any(), eq(OrderSubmitResponse.class));
	}

	@Test
	void submitOrder_addsCustomerNumberAndPassesShippingFieldsThrough() {
		doReturn(new OrderSubmitResponse(null, null, null, null))
				.when(apiClient).post(any(), any(), any(), any());

		ArgumentCaptor<com.jlg.orchestration.dto.outbound.orderSubmit.OrderSubmitRequest> captor =
				ArgumentCaptor.forClass(com.jlg.orchestration.dto.outbound.orderSubmit.OrderSubmitRequest.class);

		orderService.submitOrder(validRequest(), "CUST-001");

		verify(apiClient).post(any(), any(), captor.capture(), any());
		var ole = captor.getValue();
assertEquals("CUST-001", ole.customerNumber());
assertEquals("PREPAID", ole.freight());
assertEquals("GROUND", ole.shipViaCode());
assertEquals("DAP", ole.incoTerm());
assertEquals("Dallas", ole.namedPlace1());
assertEquals("STANDARD", ole.deliveryMethod());
	}

	@Test
	void submitOrder_mapsNestedItemAndFreightFields() {
		doReturn(new OrderSubmitResponse(null, null, null, null))
				.when(apiClient).post(any(), any(), any(), any());

		ArgumentCaptor<com.jlg.orchestration.dto.outbound.orderSubmit.OrderSubmitRequest> captor =
				ArgumentCaptor.forClass(com.jlg.orchestration.dto.outbound.orderSubmit.OrderSubmitRequest.class);

		orderService.submitOrder(validRequest(), "CUST-001");

		verify(apiClient).post(any(), any(), captor.capture(), any());
		var ole = captor.getValue();

		assertEquals("customer@example.com", ole.email());
		assertEquals("2026-09-18", ole.orderDate());
		assertEquals("ST-9001", ole.shipToNumber());
		assertEquals("85.00", ole.freightQuote().totalQuotedFreightAmount());
		assertEquals(1, ole.orderDetails().size());
		assertEquals("ITEM-1001", ole.orderDetails().get(0).itemNumber());
		var line = ole.orderDetails().get(0);
assertEquals("2", line.orderQuantity());
assertEquals("1", line.lineSequenceNumber());
assertEquals("14.25", line.taxAmount());
assertEquals("0.0825", line.taxRate());
assertEquals("125.00", line.unitPrice());
assertEquals("WH-01", line.warehouse());
		assertEquals("250.00", line.totalPrice());
	}

	@Test
	void submitOrder_sendsEmptySpecialChargesAndListPrice() {
		doReturn(new OrderSubmitResponse(null, null, null, null))
				.when(apiClient).post(any(), any(), any(), any());

		ArgumentCaptor<com.jlg.orchestration.dto.outbound.orderSubmit.OrderSubmitRequest> captor =
				ArgumentCaptor.forClass(com.jlg.orchestration.dto.outbound.orderSubmit.OrderSubmitRequest.class);

		orderService.submitOrder(validRequest(), "CUST-001");

		verify(apiClient).post(any(), any(), captor.capture(), any());
		var ole = captor.getValue();

		assertEquals(List.of(), ole.specialCharges());
		assertEquals("150.00", ole.orderDetails().get(0).listPrice());
		assertEquals("50.00", ole.orderDetails().get(0).coreReturnAmount());
		assertEquals("4.13", ole.orderDetails().get(0).coreReturnTax());
	}

	@Test
	void submitOrder_returnsClientMappedResponse() {
		var oleResponse = new OrderSubmitResponse(
				"SUBMITTED", "COM-100045", "JLG-70001234", "");

		doReturn(oleResponse).when(apiClient).post(any(), any(), any(), any());

		var response = orderService.submitOrder(validRequest(), "CUST-001");

		assertNotNull(response);
		assertEquals("COM-100045", response.comOrderNumber());
		assertEquals("JLG-70001234", response.orderId());
	}

	@Test
	void submitOrder_propagatesOutboundApiException() {
		doThrow(new OutboundApiException("upstream error", 503))
				.when(apiClient).post(any(), any(), any(), any());

		var request = validRequest();
		assertThrows(OutboundApiException.class, () -> orderService.submitOrder(request, "CUST-001"));
	}
}



