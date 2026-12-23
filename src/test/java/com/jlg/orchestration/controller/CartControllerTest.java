package com.jlg.orchestration.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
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
import com.jlg.orchestration.dto.inbound.cartItemsAvailability.CartItemsAvailabilityRequest;
import com.jlg.orchestration.dto.inbound.cartItemsAvailability.CartItemsAvailabilityResponse;
import com.jlg.orchestration.exception.GlobalExceptionHandler;
import com.jlg.orchestration.exception.OutboundApiException;
import com.jlg.orchestration.service.CartService;

@ExtendWith(MockitoExtension.class)
class CartControllerTest {

	private static final String URL = "/api/v1/cart/items-availability";

	@Mock CartService cartService;

	MockMvc mockMvc;
	ObjectMapper objectMapper = new ObjectMapper();

	@BeforeEach
	void setUp() {
		mockMvc = MockMvcBuilders
				.standaloneSetup(new CartController(cartService))
				.setControllerAdvice(new GlobalExceptionHandler())
				.build();
	}

	private static final CartItemsAvailabilityRequest VALID_REQUEST = new CartItemsAvailabilityRequest(
			"00000001",
			List.of(new CartItemsAvailabilityRequest.ItemDetail("0060023", 19)));

	private static CartItemsAvailabilityResponse validResponse() {
		var warehouse = new CartItemsAvailabilityResponse.WarehouseInfo(
				true, 0, "20261124", "222", "JLG INDUSTRIES, INC., CLINTON, PA, 15026", "CLINTON", "PA");
		var item = new CartItemsAvailabilityResponse.ItemAvailability(
				"0060023", "222", "47.0", 0, false, null, "20261124",
				true, null, null, false,  List.of(warehouse));
		return new CartItemsAvailabilityResponse(List.of(item));
	}

	// Checks the happy path: a valid request with the customer number header returns 200
	// and the body carries the service's results.
	@Test
	void getItemsAvailability_validRequest_returns200WithBody() throws Exception {
		when(cartService.getItemsAvailability(any(), any())).thenReturn(validResponse());

		mockMvc.perform(post(URL)
						.contentType(MediaType.APPLICATION_JSON)
						.header("X-Customer-Number", "1001001")
						.content(objectMapper.writeValueAsString(VALID_REQUEST)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.itemDetails").isArray())
				.andExpect(jsonPath("$.itemDetails.length()").value(1));
	}

	// Checks the response JSON the service sends back to the client.
	// Fails if a response field is renamed, removed or added.
	@Test
	void getItemsAvailability_returnsAllResponseFields() throws Exception {
		when(cartService.getItemsAvailability(any(), any())).thenReturn(validResponse());

		mockMvc.perform(post(URL)
						.contentType(MediaType.APPLICATION_JSON)
						.header("X-Customer-Number", "1001001")
						.content(objectMapper.writeValueAsString(VALID_REQUEST)))
				.andExpect(status().isOk())
				.andExpect(content().json("""
						{
						  "itemDetails": [
						    {
						      "itemNumber": "0060023",
						      "primaryWarehouse": "222",
						      "leadTime": "47.0",
						      "totalAvailability": 0,
						      "splitWarehouse": false,
						      "estimatedShipDate": "20261124",
						      "backOrderable": true,
						      "directShipItem": false,
						      "warehouseInfo": [
						        {
						          "shippable": true,
						          "qtyPerWarehouse": 0,
						          "estimatedShipDate": "20261124",
						          "warehouseId": "222",
						          "warehouseName": "JLG INDUSTRIES, INC., CLINTON, PA, 15026",
						          "city": "CLINTON",
						          "state": "PA"
						        }
						      ]
						    }
						  ]
						}
						""", true));
	}

	// Checks that when the OLE call fails, the client gets the same HTTP status OLE returned.
	// The error body should carry that status and the error message.
	@Test
	void getItemsAvailability_serviceThrowsOutboundApiException_returnsMatchingStatus() throws Exception {
		when(cartService.getItemsAvailability(any(), any()))
				.thenThrow(new OutboundApiException("downstream not found", 404));

		mockMvc.perform(post(URL)
						.contentType(MediaType.APPLICATION_JSON)
						.header("X-Customer-Number", "1001001")
						.content(objectMapper.writeValueAsString(VALID_REQUEST)))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.status").value(404))
				.andExpect(jsonPath("$.errorMessage").value("External service invocation failed"));
	}

	// Checks that an OLE failure with no HTTP status (status 0) comes back to the client as 502 Bad Gateway.
	// This is the fallback in GlobalExceptionHandler when there's no downstream status to pass through.
	@Test
	void getItemsAvailability_serviceThrowsZeroStatusException_returns502() throws Exception {
		when(cartService.getItemsAvailability(any(), any()))
				.thenThrow(new OutboundApiException("connection refused"));

		mockMvc.perform(post(URL)
						.contentType(MediaType.APPLICATION_JSON)
						.header("X-Customer-Number", "1001001")
						.content(objectMapper.writeValueAsString(VALID_REQUEST)))
				.andExpect(status().isBadGateway())
				.andExpect(jsonPath("$.status").value(502));
	}

	// Checks that the controller calls the service exactly once, with the request body and the
	// X-Customer-Number header value it received. CartServiceTest covers how they go into the OLE request.
	@Test
	void getItemsAvailability_delegatesRequestAndHeaderToService() throws Exception {
		when(cartService.getItemsAvailability(any(), any()))
				.thenReturn(new CartItemsAvailabilityResponse(List.of()));

		mockMvc.perform(post(URL)
				.contentType(MediaType.APPLICATION_JSON)
				.header("X-Customer-Number", "1001001")
				.content(objectMapper.writeValueAsString(VALID_REQUEST)));

		verify(cartService).getItemsAvailability(eq(VALID_REQUEST), eq("1001001"));
	}

	// Checks that a request that isn't JSON (here text/plain) is rejected with 415 Unsupported Media Type.
	// The service should never be called, so nothing is sent to OLE.
	@Test
	void getItemsAvailability_nonJsonContentType_rejectsWithoutCallingService() throws Exception {
		mockMvc.perform(post(URL)
					.contentType(MediaType.TEXT_PLAIN)
					.header("X-Customer-Number", "1001001")
					.content("not json"))
				.andExpect(status().isUnsupportedMediaType());

		verify(cartService, never()).getItemsAvailability(any(), any());
	}

	// The X-Customer-Number header is required on this endpoint, so a request without it gets 400
	// with a message naming the missing header. The service should never be called.
	@Test
	void getItemsAvailability_missingCustomerNumberHeader_returns400WithoutCallingService() throws Exception {
		mockMvc.perform(post(URL)
					.contentType(MediaType.APPLICATION_JSON)
					.content(objectMapper.writeValueAsString(VALID_REQUEST)))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.status").value(400))
				.andExpect(jsonPath("$.errorMessage").value("Required header 'X-Customer-Number' is missing"));

		verify(cartService, never()).getItemsAvailability(any(), any());
	}

	// Checks that a body failing validation (blank shipToNumber, quantity 0) gets 400 with one error per bad field.
	// The service should never be called.
	@Test
	void getItemsAvailability_invalidBody_returns400WithFieldErrors() throws Exception {
		var invalid = new CartItemsAvailabilityRequest(
				"", List.of(new CartItemsAvailabilityRequest.ItemDetail("0060023", 0)));

		mockMvc.perform(post(URL)
					.contentType(MediaType.APPLICATION_JSON)
					.header("X-Customer-Number", "1001001")
					.content(objectMapper.writeValueAsString(invalid)))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.status").value(400))
				.andExpect(jsonPath("$.errorDetails.length()").value(2));

		verify(cartService, never()).getItemsAvailability(any(), any());
	}
}
