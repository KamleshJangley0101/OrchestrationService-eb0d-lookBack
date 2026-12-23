package com.jlg.orchestration.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mapstruct.factory.Mappers;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.server.ResponseStatusException;

import com.jlg.orchestration.dto.inbound.orderDetail.OrderDetailResponse;
import com.jlg.orchestration.dto.outbound.orderDetail.OrderDetailSamples;
import com.jlg.orchestration.exception.GlobalExceptionHandler;
import com.jlg.orchestration.exception.OutboundApiException;
import com.jlg.orchestration.mapper.orderDetail.OrderDetailResponseMapper;
import com.jlg.orchestration.service.OrderService;

@ExtendWith(MockitoExtension.class)
class OrderControllerDetailTest {

	private static final String URL = "/api/v1/orders/{orderId}";
	private static final String ORDER_ID = "e22619760";

	private static final OrderDetailResponseMapper MAPPER = Mappers.getMapper(OrderDetailResponseMapper.class);

	@Mock OrderService orderService;

	MockMvc mockMvc;

	@BeforeEach
	void setUp() {
		mockMvc = MockMvcBuilders
				.standaloneSetup(new OrderController(orderService))
				.setControllerAdvice(new GlobalExceptionHandler())
				.build();
	}

	private static OrderDetailResponse sampleResponse() {
		return MAPPER.toClientResponse(OrderDetailSamples.oleSample());
	}

	// Checks the happy path: a GET with the customer number header returns 200
	// and the body carries the mapped order detail.
	@Test
	void getOrderDetail_returns200WithMappedBody() throws Exception {
		when(orderService.getOrderDetail(ORDER_ID, "1001001")).thenReturn(sampleResponse());

		mockMvc.perform(get(URL, ORDER_ID).header("X-Customer-Number", "1001001"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.orderId").value("e22619760"))
				.andExpect(jsonPath("$.orderDate").value("2026-09-28T00:00:00-05:00"))
				.andExpect(jsonPath("$.salesType").value("S11"))
				.andExpect(jsonPath("$.primaryFreightBillingMethod").value("P"))
				.andExpect(jsonPath("$.secondaryShipViaCode").value("28"))
				.andExpect(jsonPath("$.itemDetails[0].sequenceNumber").value(1))
				.andExpect(jsonPath("$.itemDetails[0].quantity").value(1))
				.andExpect(jsonPath("$.itemDetails[0].unitPrice").value(846.65))
				.andExpect(jsonPath("$.shippingAddress.zipCode").value("77541"));
	}

	// Checks that required fields OLE doesn't send still appear in the JSON with their type's default value.
	@Test
	void getOrderDetail_requiredFieldsMissingFromOle_areSentWithDefaults() throws Exception {
		when(orderService.getOrderDetail(ORDER_ID, "1001001")).thenReturn(sampleResponse());

		mockMvc.perform(get(URL, ORDER_ID).header("X-Customer-Number", "1001001"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.sellWarehouse").value(""))
				.andExpect(jsonPath("$.itemDetails[0].listPrice").value(0.0))
				.andExpect(jsonPath("$.totalQuotedFreightAmount").value(0.0))
				.andExpect(jsonPath("$.freightQuotedOrder").value(false));
	}

	// Checks that optional fields OLE doesn't send are left out of the JSON entirely,
	// and that dropped OLE fields (customerName, customerNumber) never appear.
	@Test
	void getOrderDetail_optionalFieldsMissingFromOle_areOmitted() throws Exception {
		when(orderService.getOrderDetail(ORDER_ID, "1001001")).thenReturn(sampleResponse());

		mockMvc.perform(get(URL, ORDER_ID).header("X-Customer-Number", "1001001"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.comOrderNumber").doesNotExist())
				.andExpect(jsonPath("$.refNumber").doesNotExist())
				.andExpect(jsonPath("$.primaryShipViaCollectAccount").doesNotExist())
				.andExpect(jsonPath("$.secondaryBrokerCode").doesNotExist())
				.andExpect(jsonPath("$.itemDetails[0].namedPlace").doesNotExist())
				.andExpect(jsonPath("$.shippingAddress.firstName").doesNotExist())
				.andExpect(jsonPath("$.shippingAddress.customerName").doesNotExist())
				.andExpect(jsonPath("$.customerNumber").doesNotExist())
				.andExpect(jsonPath("$.specialCharges").doesNotExist());
	}

	// Checks that arrays OLE sends as [] come back to the client as [], not omitted.
	@Test
	void getOrderDetail_emptyArraysFromOle_stayEmpty() throws Exception {
		when(orderService.getOrderDetail(ORDER_ID, "1001001")).thenReturn(sampleResponse());

		mockMvc.perform(get(URL, ORDER_ID).header("X-Customer-Number", "1001001"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.shipments").isEmpty())
				.andExpect(jsonPath("$.thirdPartyBillingSystem").doesNotExist());
	}

	// Checks that a request without the X-Customer-Number header is rejected with 400.
	// The service should never be called, so nothing is sent to OLE.
	@Test
	void getOrderDetail_missingCustomerNumberHeader_returns400() throws Exception {
		mockMvc.perform(get(URL, ORDER_ID))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.status").value(400))
				.andExpect(jsonPath("$.errorMessage").value("Required header 'X-Customer-Number' is missing"));

		verify(orderService, never()).getOrderDetail(any(), any());
	}

	// Checks that when the order isn't found (the service turns OLE's 404 into a ResponseStatusException),
	// the client gets 404 with "Order not found".
	@Test
	void getOrderDetail_orderNotFound_returns404() throws Exception {
		when(orderService.getOrderDetail(eq(ORDER_ID), any()))
				.thenThrow(new ResponseStatusException(HttpStatus.NOT_FOUND, "Order not found"));

		mockMvc.perform(get(URL, ORDER_ID).header("X-Customer-Number", "1001001"))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.title").value("Not Found"))
				.andExpect(jsonPath("$.status").value(404))
				.andExpect(jsonPath("$.errorMessage").value("Order not found"));
	}

	// Checks that an OLE failure with no HTTP status (status 0) comes back to the client as 502 Bad Gateway.
	@Test
	void getOrderDetail_downstreamUnreachable_returns502() throws Exception {
		when(orderService.getOrderDetail(eq(ORDER_ID), any()))
				.thenThrow(new OutboundApiException("External service invocation failed", 0));

		mockMvc.perform(get(URL, ORDER_ID).header("X-Customer-Number", "1001001"))
				.andExpect(status().isBadGateway())
				.andExpect(jsonPath("$.status").value(502));
	}
}
