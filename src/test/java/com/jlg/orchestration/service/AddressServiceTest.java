package com.jlg.orchestration.service;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.jlg.orchestration.dto.outbound.addresses.AddressItem;
import com.jlg.orchestration.dto.outbound.addresses.AddressSearchRequest;
import com.jlg.orchestration.dto.outbound.addresses.AddressSearchResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.function.Executable;
import org.mockito.ArgumentCaptor;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import org.mockito.Mock;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import com.jlg.orchestration.client.RestApiClient;
import com.jlg.orchestration.exception.OutboundApiException;

@ExtendWith(MockitoExtension.class)
class AddressServiceTest {

	@Mock RestApiClient apiClient;

	AddressService addressService;

	private static final String BASE_URL = "http://ole-apis.example.com";

	private static final com.jlg.orchestration.dto.inbound.addresses.AddressSearchRequest CLIENT_REQUEST =
			new com.jlg.orchestration.dto.inbound.addresses.AddressSearchRequest(1, 1, "test", "customerName", "asc");

	@BeforeEach
	void setUp() {
		addressService = new AddressService(apiClient, BASE_URL);
	}

	// Minimal OLE response with one item
	private static AddressSearchResponse oleResponseWithOneItem() {
		var item = new AddressItem("9150389", null, null, null, "ACME", "11 ORCHARD AVE", null, null,
				"MA", "WEBSTER", "US", "01570", null, null, null, "00000654");
		return new AddressSearchResponse(true, 1, 1, 1, 1, 1, 1, 1, true, List.of(item));
	}

	private static AddressSearchResponse oleResponseWithItems(List<AddressItem> items) {
		return new AddressSearchResponse(true, 0, 0, 1, 1, 1, 0, 0, true, items);
	}

	// Checks that the customer number from the X-Customer-Number header ends up in the request sent to OLE.
	@Test
	void searchAddresses_sendsCustomerNumberToOle() {
		doReturn(oleResponseWithOneItem()).when(apiClient).post(any(), any(), any(), any());
		ArgumentCaptor<AddressSearchRequest> captor = ArgumentCaptor.forClass(AddressSearchRequest.class);

		addressService.searchAddresses(CLIENT_REQUEST, "1001001");

		verify(apiClient).post(any(), any(), captor.capture(), any());
		assertEquals("1001001", captor.getValue().customerNumber());
	}

	// The header is optional on this endpoint, so a missing header should reach OLE as a null customer number.
	@Test
	void searchAddresses_nullCustomerNumber_sendsNullToOle() {
		doReturn(oleResponseWithOneItem()).when(apiClient).post(any(), any(), any(), any());
		ArgumentCaptor<AddressSearchRequest> captor = ArgumentCaptor.forClass(AddressSearchRequest.class);

		addressService.searchAddresses(CLIENT_REQUEST, null);

		verify(apiClient).post(any(), any(), captor.capture(), any());
		assertNull(captor.getValue().customerNumber());
	}

	// Checks that the search, paging and sort fields from the client request are copied to the OLE request.
	@Test
	void searchAddresses_mapsRequestFieldsToOleRequest() {
		doReturn(oleResponseWithOneItem()).when(apiClient).post(any(), any(), any(), any());
		ArgumentCaptor<AddressSearchRequest> captor = ArgumentCaptor.forClass(AddressSearchRequest.class);

		addressService.searchAddresses(CLIENT_REQUEST, "1001001");

		verify(apiClient).post(any(), any(), captor.capture(), any());
		assertEquals(new AddressSearchRequest(1, 1, "test", "customerName", "asc", "1001001"), captor.getValue());
	}

	// Checks that the call goes to the addresses-pagination service config with the right base URL and response type.
	@Test
	void searchAddresses_sendsRequestToAddressesPaginationEndpoint() {
		doReturn(oleResponseWithOneItem()).when(apiClient).post(any(), any(), any(), any());

		addressService.searchAddresses(CLIENT_REQUEST, "1001001");

		verify(apiClient).post(eq(BASE_URL), eq("addresses-pagination"), any(), eq(AddressSearchResponse.class));
	}

	// Checks that the OLE response is mapped to the client response, including collectionPaged -> hasMore.
	@Test
	void searchAddresses_returnsClientMappedResponse() {
		var oleItem = new AddressItem("9150389", "Test", "Test", "Test", "ACME", "11 ORCHARD AVE", "UNIT 2", "BLDG B",
				"MA", "WEBSTER", "US", "01570", "11223", "John", "test@test.com", "00000654");
		var oleResponse = new AddressSearchResponse(true, 10, 10, 10, 1, 1, 34531, 34531, true, List.of(oleItem));
		doReturn(oleResponse).when(apiClient).post(any(), any(), any(), any());

		var response = addressService.searchAddresses(CLIENT_REQUEST, "1001001");

		var expectedItem = new com.jlg.orchestration.dto.inbound.addresses.AddressItem("00000654", "ACME",
				"11 ORCHARD AVE", "UNIT 2", "BLDG B", "MA", "WEBSTER", "US", "01570", "11223", "John");
		assertEquals(new com.jlg.orchestration.dto.inbound.addresses.AddressSearchResponse(
				true, 10, 1, 1, 10, 34531, List.of(expectedItem)), response);
	}

	// Checks that collectionPaged = false from OLE comes back to the client as hasMore = false.
	@Test
	void searchAddresses_collectionPagedFalse_mapsToHasMoreFalse() {
		var oleItem = new AddressItem("9150389", null, null, null, "ACME", "11 ORCHARD AVE", null, null,
				"MA", "WEBSTER", "US", "01570", null, null, null, "00000654");
		var oleResponse = new AddressSearchResponse(false, 1, 1, 1, 1, 1, 1, 1, true, List.of(oleItem));
		doReturn(oleResponse).when(apiClient).post(any(), any(), any(), any());

		var response = addressService.searchAddresses(CLIENT_REQUEST, "1001001");

		assertFalse(response.hasMore());
	}

	// When OLE leaves out required item values, the client still gets them as "";
	// optional ones stay null.
	@Test
	void searchAddresses_missingOleValues_appliesResponseDefaults() {
		var oleItem = new AddressItem(null, null, null, null, null, null, null, null,
				null, null, null, null, null, null, null, null);
		var oleResponse = new AddressSearchResponse(false, 0, 0, 0, 0, 0, 0, 0, false, List.of(oleItem));
		doReturn(oleResponse).when(apiClient).post(any(), any(), any(), any());

		var response = addressService.searchAddresses(CLIENT_REQUEST, "1001001");

		assertEquals(new com.jlg.orchestration.dto.inbound.addresses.AddressItem(
				"", "", "", null, null, "", "", "", "", null, null), response.items().get(0));
	}

	// An empty items list from OLE means nothing matched, so the client gets a 404.
	@Test
	void searchAddresses_emptyItems_throwsNotFound() {
		doReturn(oleResponseWithItems(List.of())).when(apiClient).post(any(), any(), any(), any());

		assertNotFound(() -> addressService.searchAddresses(CLIENT_REQUEST, "1001001"));
	}

	// A missing (null) items list from OLE is treated the same as an empty one.
	@Test
	void searchAddresses_nullItems_throwsNotFound() {
		doReturn(oleResponseWithItems(null)).when(apiClient).post(any(), any(), any(), any());

		assertNotFound(() -> addressService.searchAddresses(CLIENT_REQUEST, "1001001"));
	}

	// An OLE 404 is replaced by our own 404 message instead of passing OLE's body through.
	@Test
	void searchAddresses_ole404_throwsNotFound() {
		doThrow(new OutboundApiException("Downstream service returned 404", 404, "{\"error\":\"x\"}", "application/json"))
				.when(apiClient).post(any(), any(), any(), any());

		assertNotFound(() -> addressService.searchAddresses(CLIENT_REQUEST, "1001001"));
	}

	// Checks that any other OLE failure isn't swallowed by the service, so GlobalExceptionHandler can turn it into an error response.
	@Test
	void searchAddresses_propagatesOutboundApiException() {
		doThrow(new OutboundApiException("upstream error", 503))
				.when(apiClient).post(any(), any(), any(), any());

		var ex = assertThrows(OutboundApiException.class, () -> addressService.searchAddresses(CLIENT_REQUEST, "1001001"));
		assertEquals(503, ex.getStatusCode());
	}

	private static void assertNotFound(Executable call) {
		var ex = assertThrows(ResponseStatusException.class, call);
		assertEquals(HttpStatus.NOT_FOUND, ex.getStatusCode());
		assertEquals(AddressService.NO_ADDRESSES_FOUND, ex.getReason());
	}
}
