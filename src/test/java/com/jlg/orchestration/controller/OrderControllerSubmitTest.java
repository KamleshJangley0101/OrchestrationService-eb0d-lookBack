package com.jlg.orchestration.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.validation.beanvalidation.LocalValidatorFactoryBean;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.jlg.orchestration.dto.inbound.orderSubmit.OrderSubmitRequest;
import com.jlg.orchestration.dto.inbound.orderSubmit.OrderSubmitResponse;
import com.jlg.orchestration.exception.GlobalExceptionHandler;
import com.jlg.orchestration.exception.OutboundApiException;
import com.jlg.orchestration.service.OrderService;

@ExtendWith(MockitoExtension.class)
class OrderControllerSubmitTest {

	private static final String URL = "/api/v1/orders/order-submit";

	@Mock OrderService orderService;

	MockMvc mockMvc;
	ObjectMapper objectMapper = new ObjectMapper();

	@BeforeEach
	void setUp() {
		mockMvc = MockMvcBuilders
				.standaloneSetup(new OrderController(orderService))
				.setControllerAdvice(new GlobalExceptionHandler())
				.setValidator(new LocalValidatorFactoryBean())
				.build();
	}

	private static OrderSubmitRequest validRequest() {
		var item = new OrderSubmitRequest.ItemDetail(
				1, "ITEM-1001", 2, "WH-01",
				new BigDecimal("14.25"), new BigDecimal("0.0825"),
				new BigDecimal("125.00"), new BigDecimal("150.00"), new BigDecimal("250.00"),
				new BigDecimal("50.00"), new BigDecimal("4.13"),
				null, null);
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

	private static OrderSubmitResponse accepted() {
		return new OrderSubmitResponse("COM-100045", "JLG-70001234");
	}

	@Test
	void submitOrder_validRequest_returns201WithBody() throws Exception {
		when(orderService.submitOrder(any(), eq("CUST-001"))).thenReturn(accepted());

		mockMvc.perform(post(URL)
						.contentType(MediaType.APPLICATION_JSON)
						.header("X-Customer-Number", "CUST-001")
						.content(objectMapper.writeValueAsString(validRequest())))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.comOrderNumber").value("COM-100045"))
				.andExpect(jsonPath("$.orderId").value("JLG-70001234"))
				.andExpect(jsonPath("$.orderStatus").doesNotExist())
				.andExpect(jsonPath("$.errorDescription").doesNotExist());
	}

	@Test
	void submitOrder_passesCustomerNumberHeaderToService() throws Exception {
		when(orderService.submitOrder(any(), eq("CUST-999"))).thenReturn(accepted());

		mockMvc.perform(post(URL)
						.contentType(MediaType.APPLICATION_JSON)
						.header("X-Customer-Number", "CUST-999")
						.content(objectMapper.writeValueAsString(validRequest())))
				.andExpect(status().isCreated());

		verify(orderService).submitOrder(argThat(r -> "ST-9001".equals(r.shipToNumber())), eq("CUST-999"));
	}

	@Test
	void submitOrder_missingCustomerNumberHeader_returns400() throws Exception {
		mockMvc.perform(post(URL)
						.contentType(MediaType.APPLICATION_JSON)
						.content(objectMapper.writeValueAsString(validRequest())))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.status").value(400));

		verify(orderService, never()).submitOrder(any(), any());
	}

	@Test
	void submitOrder_missingRequiredFields_returns400() throws Exception {
		mockMvc.perform(post(URL)
						.contentType(MediaType.APPLICATION_JSON)
						.header("X-Customer-Number", "CUST-001")
						.content("{\"poNumber\":\"PO-1\"}"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.status").value(400));

		verify(orderService, never()).submitOrder(any(), any());
	}

	@Test
	void submitOrder_missingPoNumber_returns400WithFieldError() throws Exception {
		var request = validRequest();
		var withoutPo = new OrderSubmitRequest(
				request.email(), request.salesType(), request.orderDate(), request.refNumber(),
				request.storeId(), request.user(), request.shipWarehouse(), request.shipToNumber(),
				"", request.shippingInstruction(), request.primaryFreightBillingMethod(),
				request.primaryShipViaCode(), request.primaryShipViaCollectAccount(),
				request.primaryIncoterm(), request.primaryNamedPlace(), request.primaryBrokerCode(),
				request.primaryDeliveryMethod(), request.secondaryFreightBillingMethod(),
				request.secondaryShipViaCode(), request.secondaryShipViaCollectAccount(),
				request.secondaryIncoterm(), request.secondaryNamedPlace(), request.secondaryBrokerCode(),
				request.secondaryDeliveryMethod(), request.contactName(), request.contactNumber(),
				request.orderComments(), request.freightQuote(), request.itemDetails());

		mockMvc.perform(post(URL)
						.contentType(MediaType.APPLICATION_JSON)
						.header("X-Customer-Number", "CUST-001")
						.content(objectMapper.writeValueAsString(withoutPo)))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.errorDetails[?(@.field == 'poNumber')]").exists());

		verify(orderService, never()).submitOrder(any(), any());
	}

	// A client still sending the retired thirdPartyBillingSystem field is accepted; the field is dropped.
	@Test
	void submitOrder_legacyThirdPartyBillingSystem_isIgnoredAndReturns201() throws Exception {
		when(orderService.submitOrder(any(), eq("CUST-001"))).thenReturn(accepted());
		var body = (com.fasterxml.jackson.databind.node.ObjectNode) objectMapper.valueToTree(validRequest());
		body.putArray("thirdPartyBillingSystem").addObject().put("name", "Acme");

		mockMvc.perform(post(URL)
						.contentType(MediaType.APPLICATION_JSON)
						.header("X-Customer-Number", "CUST-001")
						.content(objectMapper.writeValueAsString(body)))
				.andExpect(status().isCreated());

		verify(orderService).submitOrder(any(), eq("CUST-001"));
	}

	/** Valid request JSON with the given raw JSON value set as itemDetails[0].userActions. */
	private String withUserActionsJson(String userActionsJson) throws Exception {
		var body = (com.fasterxml.jackson.databind.node.ObjectNode) objectMapper.valueToTree(validRequest());
		var item = (com.fasterxml.jackson.databind.node.ObjectNode) body.get("itemDetails").get(0);
		item.set("userActions", objectMapper.readTree(userActionsJson));
		return objectMapper.writeValueAsString(body);
	}

	@Test
	void submitOrder_validUserActions_returns201() throws Exception {
		when(orderService.submitOrder(any(), eq("CUST-001"))).thenReturn(accepted());

		mockMvc.perform(post(URL)
						.contentType(MediaType.APPLICATION_JSON)
						.header("X-Customer-Number", "CUST-001")
						.content(withUserActionsJson(
								"[{\"consentType\":\"CAMPAIGN\",\"consentStatus\":\"accepted\"},"
										+ "{\"consentType\":\"RECALL\",\"consentStatus\":\"declined\"},"
										+ "{\"consentType\":\"OTHER\"}]")))
				.andExpect(status().isCreated());

		verify(orderService).submitOrder(
				argThat(r -> r.itemDetails().get(0).userActions().size() == 3
						&& "accepted".equals(r.itemDetails().get(0).userActions().get(0).consentStatus())),
				eq("CUST-001"));
	}

	@Test
	void submitOrder_invalidConsentStatus_returns400WithFieldError() throws Exception {
		mockMvc.perform(post(URL)
						.contentType(MediaType.APPLICATION_JSON)
						.header("X-Customer-Number", "CUST-001")
						.content(withUserActionsJson(
								"[{\"consentType\":\"CAMPAIGN\",\"consentStatus\":\"pending\"}]")))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.title").value("Bad Request"))
				.andExpect(jsonPath("$.status").value(400))
				.andExpect(jsonPath("$.errorDetails[0].field")
						.value("itemDetails[0].userActions[0].consentStatus"))
				.andExpect(jsonPath("$.errorDetails[0].message")
						.value("must be one of accepted, declined"));

		verify(orderService, never()).submitOrder(any(), any());
	}

	@Test
	void submitOrder_nonStringConsentStatus_returns400() throws Exception {
		mockMvc.perform(post(URL)
						.contentType(MediaType.APPLICATION_JSON)
						.header("X-Customer-Number", "CUST-001")
						.content(withUserActionsJson("[{\"consentStatus\":{}}]")))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.status").value(400));

		verify(orderService, never()).submitOrder(any(), any());
	}

	@Test
	void submitOrder_serviceThrowsOutboundApiException_returnsMatchingStatus() throws Exception {
		when(orderService.submitOrder(any(), any()))
				.thenThrow(new OutboundApiException("downstream rejected order", 409));

		mockMvc.perform(post(URL)
						.contentType(MediaType.APPLICATION_JSON)
						.header("X-Customer-Number", "CUST-001")
						.content(objectMapper.writeValueAsString(validRequest())))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.status").value(409))
				.andExpect(jsonPath("$.errorMessage").value("External service invocation failed"));
	}

	@Test
	void submitOrder_downstreamErrorBody_isWrappedInErrorResponse() throws Exception {
		String oleBody = "{\"orderStatus\":\"FAILED\",\"comOrderNumber\":\"\",\"orderId\":\"\",\"errorDescription\":\"Invalid ship-to\"}";
		when(orderService.submitOrder(any(), any()))
				.thenThrow(new OutboundApiException("Downstream service returned 400", 400, oleBody, "application/json"));

		mockMvc.perform(post(URL)
						.contentType(MediaType.APPLICATION_JSON)
						.header("X-Customer-Number", "CUST-001")
						.content(objectMapper.writeValueAsString(validRequest())))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.title").value("Bad Request"))
				.andExpect(jsonPath("$.status").value(400))
				.andExpect(jsonPath("$.errorMessage").value("Invalid ship-to"))
				.andExpect(jsonPath("$.errorDetails").doesNotExist())
				.andExpect(jsonPath("$.orderStatus").doesNotExist());
	}

	@Test
	void submitOrder_nonJsonContentType_rejectsWithoutCallingService() throws Exception {
		mockMvc.perform(post(URL)
						.contentType(MediaType.TEXT_PLAIN)
						.header("X-Customer-Number", "CUST-001")
						.content("not json"))
				.andExpect(status().isUnsupportedMediaType());

		verify(orderService, never()).submitOrder(any(), any());
	}
}



