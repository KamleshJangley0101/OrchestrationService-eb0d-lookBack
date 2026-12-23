package com.jlg.orchestration.controller;

import static org.hamcrest.Matchers.hasKey;
import static org.hamcrest.Matchers.not;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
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
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.server.ResponseStatusException;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.jlg.orchestration.dto.inbound.addresses.AddressItem;
import com.jlg.orchestration.dto.inbound.addresses.AddressSearchRequest;
import com.jlg.orchestration.dto.inbound.addresses.AddressSearchResponse;
import com.jlg.orchestration.exception.GlobalExceptionHandler;
import com.jlg.orchestration.exception.OutboundApiException;
import com.jlg.orchestration.service.AddressService;

@ExtendWith(MockitoExtension.class)
class AddressControllerTest {

	private static final String URL = "/api/v1/addresses/search";

	@Mock AddressService addressService;

	MockMvc mockMvc;
	ObjectMapper objectMapper = new ObjectMapper();

	@BeforeEach
	void setUp() {
		mockMvc = MockMvcBuilders
				.standaloneSetup(new AddressController(addressService))
				.setControllerAdvice(new GlobalExceptionHandler())
				.build();
	}

	private static final AddressSearchRequest VALID_REQUEST =
			new AddressSearchRequest(1, 1, null, "customerName", "asc");

	private static AddressSearchResponse emptyResponse() {
		return new AddressSearchResponse(false, 1, 1, 0, 0, 0, List.of());
	}

	// Checks the happy path: a valid search with the customer number header returns 200
	// and the body carries the service's results.
	@Test
	void search_validRequest_returns200WithBody() throws Exception {
		var item = new AddressItem("SHIP-001", "", "11 ORCHARD AVE", null, null,
				"MA", "WEBSTER", "US", "01570", null, null);
		var response = new AddressSearchResponse(false, 1, 1, 1, 1, 1, List.of(item));
		when(addressService.searchAddresses(any(), any())).thenReturn(response);

		mockMvc.perform(post(URL)
						.contentType(MediaType.APPLICATION_JSON)
						.header("X-Customer-Number", "1001001")
						.content(objectMapper.writeValueAsString(VALID_REQUEST)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.totalResults").value(1))
				.andExpect(jsonPath("$.items").isArray());
	}

	// Checks the response JSON the service sends back to the client.
	// Fails if a response field is renamed, removed or added.
	@Test
	void search_returnsAllResponseFields() throws Exception {
		var item = new AddressItem("00000654", "ACME", "11 ORCHARD AVE", "UNIT 2", "BLDG B",
				"MA", "WEBSTER", "US", "01570", "508-555-0100", "John");
		var response = new AddressSearchResponse(true, 1, 1, 1, 1, 34531, List.of(item));
		when(addressService.searchAddresses(any(), any())).thenReturn(response);

		mockMvc.perform(post(URL)
						.contentType(MediaType.APPLICATION_JSON)
						.content(objectMapper.writeValueAsString(VALID_REQUEST)))
				.andExpect(status().isOk())
				.andExpect(content().json("""
						{
						  "hasMore": true,
						  "limit": 1,
						  "offset": 1,
						  "startingIndex": 1,
						  "endingIndex": 1,
						  "totalResults": 34531,
						  "items": [
						    {
						      "shipToNumber": "00000654",
						      "companyName": "ACME",
						      "address1": "11 ORCHARD AVE",
						      "address2": "UNIT 2",
						      "address3": "BLDG B",
						      "state": "MA",
						      "city": "WEBSTER",
						      "country": "US",
						      "zipCode": "01570",
						      "phoneNumber": "508-555-0100",
						      "contactName": "John"
						    }
						  ]
						}
						""", true));
	}

	// Optional item fields with no value (address2, address3, phoneNumber, contactName)
	// must be left out of the JSON rather than sent as null.
	@Test
	void search_nullOptionalItemFields_areOmitted() throws Exception {
		var item = new AddressItem("00000654", "", "11 ORCHARD AVE", null, null,
				"MA", "WEBSTER", "US", "01570", null, null);
		var response = new AddressSearchResponse(false, 1, 1, 1, 1, 1, List.of(item));
		when(addressService.searchAddresses(any(), any())).thenReturn(response);

		mockMvc.perform(post(URL)
						.contentType(MediaType.APPLICATION_JSON)
						.content(objectMapper.writeValueAsString(VALID_REQUEST)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.items[0].companyName").value(""))
				.andExpect(jsonPath("$.items[0]", not(hasKey("address2"))))
				.andExpect(jsonPath("$.items[0]", not(hasKey("address3"))))
				.andExpect(jsonPath("$.items[0]", not(hasKey("phoneNumber"))))
				.andExpect(jsonPath("$.items[0]", not(hasKey("contactName"))));
	}

	// Checks that when the OLE call fails, the client gets the same HTTP status OLE returned.
	// The error body should carry that status and the error message.
	@Test
	void search_serviceThrowsOutboundApiException_returnsMatchingStatus() throws Exception {
		when(addressService.searchAddresses(any(), any()))
				.thenThrow(new OutboundApiException("downstream not found", 404));

		mockMvc.perform(post(URL)
						.contentType(MediaType.APPLICATION_JSON)
						.content(objectMapper.writeValueAsString(VALID_REQUEST)))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.status").value(404))
				.andExpect(jsonPath("$.errorMessage").value("External service invocation failed"));
	}

	// Checks the 404 body the client gets when no addresses match
	@Test
	void search_noAddressesFound_returns404WithMessage() throws Exception {
		when(addressService.searchAddresses(any(), any()))
				.thenThrow(new ResponseStatusException(HttpStatus.NOT_FOUND, "There are no addresses matching the criteria"));

		mockMvc.perform(post(URL)
						.contentType(MediaType.APPLICATION_JSON)
						.content(objectMapper.writeValueAsString(VALID_REQUEST)))
				.andExpect(status().isNotFound())
				.andExpect(content().json("""
						{
						  "title": "Not Found",
						  "status": 404,
						  "errorMessage": "There are no addresses matching the criteria"
						}
						""", true));
	}

	// Checks that an OLE failure with no HTTP status (status 0) comes back to the client as 502 Bad Gateway.
	// This is the fallback in GlobalExceptionHandler when there's no downstream status to pass through.
	@Test
	void search_serviceThrowsZeroStatusException_returns502() throws Exception {
		when(addressService.searchAddresses(any(), any()))
				.thenThrow(new OutboundApiException("connection refused"));

		mockMvc.perform(post(URL)
						.contentType(MediaType.APPLICATION_JSON)
						.content(objectMapper.writeValueAsString(VALID_REQUEST)))
				.andExpect(status().isBadGateway())
				.andExpect(jsonPath("$.status").value(502));
	}

	// Checks that the controller calls the service exactly once, with the request body it received.
	@Test
	void search_delegatesRequestToService() throws Exception {
		when(addressService.searchAddresses(any(), any())).thenReturn(emptyResponse());

		mockMvc.perform(post(URL)
				.contentType(MediaType.APPLICATION_JSON)
				.content(objectMapper.writeValueAsString(VALID_REQUEST)));

		verify(addressService).searchAddresses(eq(VALID_REQUEST), any());
	}

	// Checks that a request that isn't JSON (here text/plain) is rejected with 415 Unsupported Media Type.
	// The service should never be called, so nothing is sent to OLE.
	@Test
	void search_nonJsonContentType_rejectsWithoutCallingService() throws Exception {
		mockMvc.perform(post(URL)
					.contentType(MediaType.TEXT_PLAIN)
					.content("not json"))
				.andExpect(status().isUnsupportedMediaType());

		verify(addressService, never()).searchAddresses(any(), any());
	}

	// Checks that the X-Customer-Number header value is passed to the service unchanged.
	// AddressServiceTest covers the next step, where it goes into the OLE request.
	@Test
	void search_forwardsCustomerNumberHeaderToService() throws Exception {
		when(addressService.searchAddresses(any(), any())).thenReturn(emptyResponse());

		mockMvc.perform(post(URL)
					.contentType(MediaType.APPLICATION_JSON)
					.header("X-Customer-Number", "1001001")
					.content(objectMapper.writeValueAsString(VALID_REQUEST)))
				.andExpect(status().isOk());

		verify(addressService).searchAddresses(any(), eq("1001001"));
	}

	// The X-Customer-Number header is optional here, so a request without it should still succeed.
	// The service gets null for the customer number.
	@Test
	void search_missingCustomerNumberHeader_passesNullToService() throws Exception {
		when(addressService.searchAddresses(any(), any())).thenReturn(emptyResponse());

		mockMvc.perform(post(URL)
					.contentType(MediaType.APPLICATION_JSON)
					.content(objectMapper.writeValueAsString(VALID_REQUEST)))
				.andExpect(status().isOk());

		verify(addressService).searchAddresses(any(), isNull());
	}

	// Every field is optional, so an empty body is accepted; the mapper fills in the defaults.
	@Test
	void search_emptyBody_returns200() throws Exception {
		when(addressService.searchAddresses(any(), any())).thenReturn(emptyResponse());

		mockMvc.perform(post(URL)
					.contentType(MediaType.APPLICATION_JSON)
					.content("{}"))
				.andExpect(status().isOk());
	}


	// A sortBy value outside the allowed list is rejected with 400 before OLE is called.
	@Test
	void search_invalidSortBy_returns400WithoutCallingService() throws Exception {
		mockMvc.perform(post(URL)
					.contentType(MediaType.APPLICATION_JSON)
					.content("""
							{"sortBy": "postalCode"}"""))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.errorDetails[0].field").value("sortBy"));

		verify(addressService, never()).searchAddresses(any(), any());
	}

	// A sortDir value other than asc/desc is rejected with 400 before OLE is called.
	@Test
	void search_invalidSortDir_returns400WithoutCallingService() throws Exception {
		mockMvc.perform(post(URL)
					.contentType(MediaType.APPLICATION_JSON)
					.content("""
							{"sortDir": "up"}"""))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.errorDetails[0].field").value("sortDir"));

		verify(addressService, never()).searchAddresses(any(), any());
	}

	// A negative limit is rejected with 400 before OLE is called.
	@Test
	void search_negativeLimit_returns400WithoutCallingService() throws Exception {
		mockMvc.perform(post(URL)
					.contentType(MediaType.APPLICATION_JSON)
					.content("""
							{"limit": -1}"""))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.errorDetails[0].field").value("limit"));

		verify(addressService, never()).searchAddresses(any(), any());
	}

	// A zero limit is rejected with 400 before OLE is called.
	@Test
	void search_zeroLimit_returns400WithoutCallingService() throws Exception {
		mockMvc.perform(post(URL)
					.contentType(MediaType.APPLICATION_JSON)
					.content("""
							{"limit": 0}"""))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.errorDetails[0].field").value("limit"))
				.andExpect(jsonPath("$.errorDetails[0].message").value("must be greater than or equal to 1"));

		verify(addressService, never()).searchAddresses(any(), any());
	}

	// A negative offset is rejected with 400 before OLE is called.
	@Test
	void search_negativeOffset_returns400WithoutCallingService() throws Exception {
		mockMvc.perform(post(URL)
					.contentType(MediaType.APPLICATION_JSON)
					.content("""
							{"offset": -1}"""))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.errorDetails[0].field").value("offset"));

		verify(addressService, never()).searchAddresses(any(), any());
	}

	// A zero offset is rejected with 400 before OLE is called.
	@Test
	void search_zeroOffset_returns400WithoutCallingService() throws Exception {
		mockMvc.perform(post(URL)
					.contentType(MediaType.APPLICATION_JSON)
					.content("""
							{"offset": 0}"""))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.errorDetails[0].field").value("offset"))
				.andExpect(jsonPath("$.errorDetails[0].message").value("must be greater than or equal to 1"));

		verify(addressService, never()).searchAddresses(any(), any());
	}

	// A non-integer limit can't be deserialized, so the client gets 400 Bad Request.
	@Test
	void search_nonIntegerLimit_returns400WithoutCallingService() throws Exception {
		mockMvc.perform(post(URL)
					.contentType(MediaType.APPLICATION_JSON)
					.content("""
							{"limit": "abc"}"""))
				.andExpect(status().isBadRequest());

		verify(addressService, never()).searchAddresses(any(), any());
	}
}
