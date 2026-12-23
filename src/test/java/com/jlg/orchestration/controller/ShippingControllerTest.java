package com.jlg.orchestration.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.jlg.orchestration.dto.inbound.shippingInfo.ShippingInfoRequest;
import com.jlg.orchestration.dto.inbound.shippingInfo.ShippingInfoResponse;
import com.jlg.orchestration.exception.GlobalExceptionHandler;
import com.jlg.orchestration.exception.OutboundApiException;
import com.jlg.orchestration.service.ShippingService;

@ExtendWith(MockitoExtension.class)
class ShippingControllerTest {

	@Mock ShippingService shippingService;

	MockMvc mockMvc;
	ObjectMapper objectMapper = new ObjectMapper();

	@BeforeEach
	void setUp() {
		mockMvc = MockMvcBuilders
				.standaloneSetup(new ShippingController(shippingService))
				.setControllerAdvice(new GlobalExceptionHandler())
				.build();
	}

	private static final String CUSTOMER_NUMBER = "CUST-001";

	private static final ShippingInfoRequest VALID_REQUEST = new ShippingInfoRequest(
			100.0, "PREPAID", "COLLECT", "WH01", "R", "SHIP-001",
			"NONE", "UPS", "FRX",
			List.of(new ShippingInfoRequest.ItemDetail("ITEM-001", 10, 5, 20.0, 18.0)));

	@Test
	void getShippingInfo_validRequest_returns200WithBody() throws Exception {
		ShippingInfoResponse response = new ShippingInfoResponse(true, List.of(), List.of(), List.of());
		when(shippingService.getShippingInfo(any(), any())).thenReturn(response);

		mockMvc.perform(post("/api/v1/shipping/shipping-options")
						.contentType(MediaType.APPLICATION_JSON)
						.header("X-Customer-Number", CUSTOMER_NUMBER)
						.content(objectMapper.writeValueAsString(VALID_REQUEST)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.freeFreightEligible").value(true));
	}

	@Test
	void getShippingInfo_returnsAllResponseFields() throws Exception {
		var salesType = new ShippingInfoResponse.SalesType("R", "Retail");
		var instruction = new ShippingInfoResponse.ShippingInstruction("NONE", "No instruction");
		var item = new ShippingInfoResponse.ItemDetail("1001091125", 1, 1);
		var option = new ShippingInfoResponse.ShippingOption(
				"DHL", "DHL WW", 0.0, true, "EXPRESS", "711", "ACC-1", true, true);
		var broker = new ShippingInfoResponse.Broker(
				"ICE CORP", "101", "1600 COURTNEYPARK DR E", null, null, "MISSISSAUGA", "ON", "CA", "L5T2W8");
		var billingMethod = new ShippingInfoResponse.FreightBillingMethod("P", "Prepaid Freight");
		var incoterm = new ShippingInfoResponse.Incoterm("CPT", "Carriage Paid To (CPT)");
		var freightType = new ShippingInfoResponse.FreightType(
				"Parcel", "P", "Primary", true, true, false, true, 42.5,
				List.of(item), List.of(option), List.of(broker), List.of(billingMethod), List.of(incoterm));
		ShippingInfoResponse response = new ShippingInfoResponse(
				false, List.of(freightType), List.of(salesType), List.of(instruction));
		when(shippingService.getShippingInfo(any(), any())).thenReturn(response);

		mockMvc.perform(post("/api/v1/shipping/shipping-options")
						.contentType(MediaType.APPLICATION_JSON)
						.header("X-Customer-Number", CUSTOMER_NUMBER)
						.content(objectMapper.writeValueAsString(VALID_REQUEST)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.freeFreightEligible").value(false))
				.andExpect(jsonPath("$.salesTypes[0].code").value("R"))
				.andExpect(jsonPath("$.shippingInstructions[0].code").value("NONE"))
				.andExpect(jsonPath("$.freightTypes[0].freightShippingMethod").value("Parcel"))
				.andExpect(jsonPath("$.freightTypes[0].freightBillingMethod").value("P"))
				.andExpect(jsonPath("$.freightTypes[0].freightType").value("Primary"))
				.andExpect(jsonPath("$.freightTypes[0].incotermRequired").value(true))
				.andExpect(jsonPath("$.freightTypes[0].brokerRequired").value(true))
				.andExpect(jsonPath("$.freightTypes[0].collectAccountRequired").value(false))
				.andExpect(jsonPath("$.freightTypes[0].freightQuotePercentage").value(true))
				.andExpect(jsonPath("$.freightTypes[0].freightQuoteAmount").value(42.5))
				.andExpect(jsonPath("$.freightTypes[0].itemDetails[0].itemNumber").value("1001091125"))
				.andExpect(jsonPath("$.freightTypes[0].itemDetails[0].quantity").value(1))
				.andExpect(jsonPath("$.freightTypes[0].shippingOptions[0].shipViaCode").value("711"))
				.andExpect(jsonPath("$.freightTypes[0].shippingOptions[0].default").value(true))
				.andExpect(jsonPath("$.freightTypes[0].shippingOptions[0].freightQuoteAmount").value(0.0))
				.andExpect(jsonPath("$.freightTypes[0].shippingOptions[0].freightQuotedOrder").value(true))
				.andExpect(jsonPath("$.freightTypes[0].brokers[0].brokerCode").value("101"))
				.andExpect(jsonPath("$.freightTypes[0].brokers[0].address2").doesNotExist())
				.andExpect(jsonPath("$.freightTypes[0].freightBillingMethods[0].code").value("P"))
				.andExpect(jsonPath("$.freightTypes[0].incoterms[0].code").value("CPT"));
	}

	@Test
	void getShippingInfo_missingFields_requiredDefaultedOptionalOmitted() throws Exception {
		var option = new ShippingInfoResponse.ShippingOption(null, null, null, false, null, null, null, false, false);
		var freightType = new ShippingInfoResponse.FreightType(
				null, null, null, false, false, false, false, 0.0, null, List.of(option), null, null, null);
		ShippingInfoResponse response = new ShippingInfoResponse(false, List.of(freightType), null, null);
		when(shippingService.getShippingInfo(any(), any())).thenReturn(response);

		mockMvc.perform(post("/api/v1/shipping/shipping-options")
						.contentType(MediaType.APPLICATION_JSON)
						.header("X-Customer-Number", CUSTOMER_NUMBER)
						.content(objectMapper.writeValueAsString(VALID_REQUEST)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.salesTypes").isEmpty())
				.andExpect(jsonPath("$.shippingInstructions").isEmpty())
				.andExpect(jsonPath("$.freightTypes[0].freightShippingMethod").value(""))
				.andExpect(jsonPath("$.freightTypes[0].freightBillingMethod").value(""))
				.andExpect(jsonPath("$.freightTypes[0].freightType").value(""))
				.andExpect(jsonPath("$.freightTypes[0].freightQuotePercentage").value(false))
				.andExpect(jsonPath("$.freightTypes[0].freightQuoteAmount").value(0.0))
				.andExpect(jsonPath("$.freightTypes[0].itemDetails").isEmpty())
				.andExpect(jsonPath("$.freightTypes[0].brokers").doesNotExist())
				.andExpect(jsonPath("$.freightTypes[0].freightBillingMethods").doesNotExist())
				.andExpect(jsonPath("$.freightTypes[0].incoterms").doesNotExist())
				.andExpect(jsonPath("$.freightTypes[0].shippingOptions[0].description").value(""))
				.andExpect(jsonPath("$.freightTypes[0].shippingOptions[0].shipViaCode").value(""))
				.andExpect(jsonPath("$.freightTypes[0].shippingOptions[0].enable").value(false))
				.andExpect(jsonPath("$.freightTypes[0].shippingOptions[0].default").value(false))
				.andExpect(jsonPath("$.freightTypes[0].shippingOptions[0].freightQuotedOrder").value(false))
				.andExpect(jsonPath("$.freightTypes[0].shippingOptions[0].carrier").doesNotExist())
				.andExpect(jsonPath("$.freightTypes[0].shippingOptions[0].freightQuoteAmount").doesNotExist())
				.andExpect(jsonPath("$.freightTypes[0].shippingOptions[0].serviceLevel").doesNotExist())
				.andExpect(jsonPath("$.freightTypes[0].shippingOptions[0].collectAccountNumber").doesNotExist());
	}

	@Test
	void getShippingInfo_serviceThrowsOutboundApiException_returnsMatchingStatus() throws Exception {
		when(shippingService.getShippingInfo(any(), any())).thenThrow(new OutboundApiException("downstream not found", 404));

		mockMvc.perform(post("/api/v1/shipping/shipping-options")
						.contentType(MediaType.APPLICATION_JSON)
						.header("X-Customer-Number", CUSTOMER_NUMBER)
						.content(objectMapper.writeValueAsString(VALID_REQUEST)))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.status").value(404))
				.andExpect(jsonPath("$.errorMessage").value("External service invocation failed"));
	}

	@Test
	void getShippingInfo_serviceThrowsZeroStatusException_returns502() throws Exception {
		// OutboundApiException with statusCode=0 maps to 502 in GlobalExceptionHandler
		when(shippingService.getShippingInfo(any(), any())).thenThrow(new OutboundApiException("connection refused"));

		mockMvc.perform(post("/api/v1/shipping/shipping-options")
						.contentType(MediaType.APPLICATION_JSON)
						.header("X-Customer-Number", CUSTOMER_NUMBER)
						.content(objectMapper.writeValueAsString(VALID_REQUEST)))
				.andExpect(status().isBadGateway())
				.andExpect(jsonPath("$.status").value(502));
	}

	@Test
	void getShippingInfo_delegatesRequestAndCustomerNumberToService() throws Exception {
		ShippingInfoResponse response = new ShippingInfoResponse(false, List.of(), List.of(), List.of());
		when(shippingService.getShippingInfo(any(), any())).thenReturn(response);

		mockMvc.perform(post("/api/v1/shipping/shipping-options")
				.contentType(MediaType.APPLICATION_JSON)
				.header("X-Customer-Number", "HDR-CUST")
				.content(objectMapper.writeValueAsString(VALID_REQUEST)));

		verify(shippingService).getShippingInfo(any(), eq("HDR-CUST"));
	}

	@Test
	void getShippingInfo_nonJsonContentType_rejectsWithoutCallingService() throws Exception {
		mockMvc.perform(post("/api/v1/shipping/shipping-options")
					.contentType(MediaType.TEXT_PLAIN)
					.header("X-Customer-Number", CUSTOMER_NUMBER)
					.content("not json"))
				.andExpect(status().isUnsupportedMediaType());

		verify(shippingService, never()).getShippingInfo(any(), any());
	}

	// The X-Customer-Number header is required on this endpoint, so a request without it gets 400
	@Test
	void getShippingInfo_missingCustomerNumberHeader_returns400() throws Exception {
		mockMvc.perform(post("/api/v1/shipping/shipping-options")
					.contentType(MediaType.APPLICATION_JSON)
					.content(objectMapper.writeValueAsString(VALID_REQUEST)))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.errorMessage").value("Required header 'X-Customer-Number' is missing"));

		verify(shippingService, never()).getShippingInfo(any(), any());
	}

	@Test
	void getShippingInfo_missingCartTotal_returns400() throws Exception {
		var request = new ShippingInfoRequest(
				null, null, null, null, null, "SHIP-001", null, null, null,
				List.of(new ShippingInfoRequest.ItemDetail("ITEM-001", 10, 5, 20.0, 18.0)));

		mockMvc.perform(post("/api/v1/shipping/shipping-options")
					.contentType(MediaType.APPLICATION_JSON)
					.header("X-Customer-Number", CUSTOMER_NUMBER)
					.content(objectMapper.writeValueAsString(request)))
				.andExpect(status().isBadRequest());

		verify(shippingService, never()).getShippingInfo(any(), any());
	}

	@Test
	void getShippingInfo_missingItemFields_returns400() throws Exception {
		var request = new ShippingInfoRequest(
				100.0, null, null, null, null, "SHIP-001", null, null, null,
				List.of(new ShippingInfoRequest.ItemDetail("ITEM-001", null, null, null, null)));

		mockMvc.perform(post("/api/v1/shipping/shipping-options")
					.contentType(MediaType.APPLICATION_JSON)
					.header("X-Customer-Number", CUSTOMER_NUMBER)
					.content(objectMapper.writeValueAsString(request)))
				.andExpect(status().isBadRequest());

		verify(shippingService, never()).getShippingInfo(any(), any());
	}
}
