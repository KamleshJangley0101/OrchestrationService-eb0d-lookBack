package com.jlg.orchestration.service;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.jlg.orchestration.dto.outbound.cartItemsAvailability.CartItemsAvailabilityRequest;
import com.jlg.orchestration.dto.outbound.cartItemsAvailability.CartItemsAvailabilityResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import org.mockito.Mock;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import org.mockito.junit.jupiter.MockitoExtension;

import com.jlg.orchestration.client.RestApiClient;
import com.jlg.orchestration.exception.OutboundApiException;

@ExtendWith(MockitoExtension.class)
class CartServiceTest {

	@Mock RestApiClient apiClient;

	CartService cartService;

	private static final String BASE_URL = "http://ole-apis.example.com";

	private static final com.jlg.orchestration.dto.inbound.cartItemsAvailability.CartItemsAvailabilityRequest CLIENT_REQUEST =
			new com.jlg.orchestration.dto.inbound.cartItemsAvailability.CartItemsAvailabilityRequest(
					"00000001",
					List.of(new com.jlg.orchestration.dto.inbound.cartItemsAvailability.CartItemsAvailabilityRequest.ItemDetail("0060023", 19)));

	@BeforeEach
	void setUp() {
		cartService = new CartService(apiClient, BASE_URL);
	}

	private static CartItemsAvailabilityResponse.WarehouseInfo oleWarehouse(String id, String shippable, int qty) {
		return new CartItemsAvailabilityResponse.WarehouseInfo(
				shippable, qty, "20261124", id, "Warehouse " + id, "CLINTON", "PA");
	}

	private static CartItemsAvailabilityResponse oleResponseWith(CartItemsAvailabilityResponse.WarehouseInfo... warehouses) {
		var item = new CartItemsAvailabilityResponse.ItemAvailability(
				"0060023", "222", "47.0", 17, "N", "Ships from a secondary warehouse.", "20261124",
				true, "On backorder.", "Partial quantities may ship sooner.", false, true, List.of(warehouses));
		return new CartItemsAvailabilityResponse(List.of(item));
	}

	private static CartItemsAvailabilityResponse validOleResponse() {
		var warehouse = new CartItemsAvailabilityResponse.WarehouseInfo(
				"Y", 17, "20261124", "222", "JLG INDUSTRIES, INC., CLINTON, PA, 15026", "CLINTON", "PA");
		var item = new CartItemsAvailabilityResponse.ItemAvailability(
				"0060023", "222", "47.0", 17, "N", "Ships from a secondary warehouse.", "20261124",
				true, "On backorder.", "Partial quantities may ship sooner.", false, true, List.of(warehouse));
		return new CartItemsAvailabilityResponse(List.of(item));
	}

	private List<String> returnedWarehouseIds() {
		return cartService.getItemsAvailability(CLIENT_REQUEST, "1001001")
				.itemDetails().get(0).warehouseInfo().stream()
				.map(com.jlg.orchestration.dto.inbound.cartItemsAvailability.CartItemsAvailabilityResponse.WarehouseInfo::warehouseId)
				.toList();
	}

	// Checks that the customer number from the X-Customer-Number header ends up in the request sent to OLE.
	@Test
	void getItemsAvailability_sendsCustomerNumberToOle() {
		doReturn(validOleResponse()).when(apiClient).post(any(), any(), any(), any());
		ArgumentCaptor<CartItemsAvailabilityRequest> captor = ArgumentCaptor.forClass(CartItemsAvailabilityRequest.class);

		cartService.getItemsAvailability(CLIENT_REQUEST, "1001001");

		verify(apiClient).post(any(), any(), captor.capture(), any());
		assertEquals("1001001", captor.getValue().customerNumber());
	}

	// Checks that the ship-to number and the item list from the client request are copied to the OLE request.
	@Test
	void getItemsAvailability_mapsRequestFieldsToOleRequest() {
		doReturn(validOleResponse()).when(apiClient).post(any(), any(), any(), any());
		ArgumentCaptor<CartItemsAvailabilityRequest> captor = ArgumentCaptor.forClass(CartItemsAvailabilityRequest.class);

		cartService.getItemsAvailability(CLIENT_REQUEST, "1001001");

		verify(apiClient).post(any(), any(), captor.capture(), any());
		assertEquals(new CartItemsAvailabilityRequest("1001001", "00000001",
				List.of(new CartItemsAvailabilityRequest.ItemDetail("0060023", 19))), captor.getValue());
	}

	// Checks that the call goes to the cart-items-availability service config with the right base URL and response type.
	@Test
	void getItemsAvailability_sendsRequestToCartItemsAvailabilityEndpoint() {
		doReturn(validOleResponse()).when(apiClient).post(any(), any(), any(), any());

		cartService.getItemsAvailability(CLIENT_REQUEST, "1001001");

		verify(apiClient).post(eq(BASE_URL), eq("cart-items-availability"), any(), eq(CartItemsAvailabilityResponse.class));
	}

	// Checks that the OLE response is mapped to the client response, including the nested warehouse list.
	@Test
	void getItemsAvailability_returnsClientMappedResponse() {
		doReturn(validOleResponse()).when(apiClient).post(any(), any(), any(), any());

		var response = cartService.getItemsAvailability(CLIENT_REQUEST, "1001001");

		var expectedWarehouse = new com.jlg.orchestration.dto.inbound.cartItemsAvailability.CartItemsAvailabilityResponse.WarehouseInfo(
				true, 17, "20261124", "222", "JLG INDUSTRIES, INC., CLINTON, PA, 15026", "CLINTON", "PA");
		var expectedItem = new com.jlg.orchestration.dto.inbound.cartItemsAvailability.CartItemsAvailabilityResponse.ItemAvailability(
				"0060023", "222", "47.0", 17, false, "Ships from a secondary warehouse.", "20261124",
				true, "On backorder.", "Partial quantities may ship sooner.", false,  List.of(expectedWarehouse));
		assertEquals(new com.jlg.orchestration.dto.inbound.cartItemsAvailability.CartItemsAvailabilityResponse(List.of(expectedItem)),
				response);
	}

	// AC: a warehouse with "shippable": false is not returned.
	@Test
	void getItemsAvailability_dropsWarehouseThatIsNotShippable() {
		doReturn(oleResponseWith(oleWarehouse("222", "Y", 5), oleWarehouse("401", "N", 10)))
				.when(apiClient).post(any(), any(), any(), any());

		assertEquals(List.of("222"), returnedWarehouseIds());
	}

	// AC: a warehouse with "qtyPerWarehouse": 0 is not returned.
	@Test
	void getItemsAvailability_dropsWarehouseWithZeroQuantity() {
		doReturn(oleResponseWith(oleWarehouse("222", "Y", 5), oleWarehouse("401", "Y", 0)))
				.when(apiClient).post(any(), any(), any(), any());

		assertEquals(List.of("222"), returnedWarehouseIds());
	}

	// The bug report: a warehouse that is both not shippable and has no stock is not returned.
	@Test
	void getItemsAvailability_dropsWarehouseThatIsNotShippableAndHasZeroQuantity() {
		doReturn(oleResponseWith(oleWarehouse("222", "Y", 5), oleWarehouse("401", "N", 0)))
				.when(apiClient).post(any(), any(), any(), any());

		assertEquals(List.of("222"), returnedWarehouseIds());
	}

	// A missing shippable flag from OLE maps to false, so that warehouse is dropped too.
	@Test
	void getItemsAvailability_dropsWarehouseWithMissingShippableFlag() {
		doReturn(oleResponseWith(oleWarehouse("222", "Y", 5), oleWarehouse("401", null, 10)))
				.when(apiClient).post(any(), any(), any(), any());

		assertEquals(List.of("222"), returnedWarehouseIds());
	}

	// When no warehouse qualifies, the item is still returned with an empty warehouse list.
	@Test
	void getItemsAvailability_returnsEmptyWarehouseListWhenNoneQualify() {
		doReturn(oleResponseWith(oleWarehouse("401", "N", 0), oleWarehouse("500", "Y", 0)))
				.when(apiClient).post(any(), any(), any(), any());

		var items = cartService.getItemsAvailability(CLIENT_REQUEST, "1001001").itemDetails();

		assertEquals(1, items.size());
		assertEquals("0060023", items.get(0).itemNumber());
		assertTrue(items.get(0).warehouseInfo().isEmpty());
	}

	// Keeps warehouses in the order OLE sent them.
	@Test
	void getItemsAvailability_keepsOrderOfQualifyingWarehouses() {
		doReturn(oleResponseWith(oleWarehouse("401", "Y", 3), oleWarehouse("500", "N", 9), oleWarehouse("222", "Y", 1)))
				.when(apiClient).post(any(), any(), any(), any());

		assertEquals(List.of("401", "222"), returnedWarehouseIds());
	}

	// OLE returning no body gives an empty item list, not a null response.
	@Test
	void getItemsAvailability_noOleBody_returnsEmptyItemList() {
		doReturn(null).when(apiClient).post(any(), any(), any(), any());

		assertTrue(cartService.getItemsAvailability(CLIENT_REQUEST, "1001001").itemDetails().isEmpty());
	}

	// Checks that an OLE failure isn't swallowed by the service, so GlobalExceptionHandler can turn it into an error response.
	@Test
	void getItemsAvailability_propagatesOutboundApiException() {
		doThrow(new OutboundApiException("upstream error", 503))
				.when(apiClient).post(any(), any(), any(), any());

		assertThrows(OutboundApiException.class, () -> cartService.getItemsAvailability(CLIENT_REQUEST, "1001001"));
	}
}

