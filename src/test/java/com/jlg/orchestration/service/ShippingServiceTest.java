package com.jlg.orchestration.service;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.jlg.orchestration.dto.outbound.shippingInfo.ShippingInfoRequest;
import com.jlg.orchestration.dto.outbound.shippingInfo.ShippingInfoResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import org.mockito.Mock;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.verify;
import org.mockito.junit.jupiter.MockitoExtension;

import com.jlg.orchestration.client.RestApiClient;
import com.jlg.orchestration.exception.OutboundApiException;

@ExtendWith(MockitoExtension.class)
class ShippingServiceTest {

	@Mock RestApiClient apiClient;

	ShippingService shippingService;

	private static final String BASE_URL = "http://ole-apis.example.com";
	private static final Class<ShippingInfoResponse> OLE_RESPONSE_CLASS =
			ShippingInfoResponse.class;

	@BeforeEach
	void setUp() {
		shippingService = new ShippingService(apiClient, BASE_URL);
	}

	@Test
	void getShippingInfo_returnsClientMappedResponse() {
		var item = new com.jlg.orchestration.dto.inbound.shippingInfo.ShippingInfoRequest.ItemDetail("ITEM-001", 5, 3, 10.0, 9.0);
		var request = new com.jlg.orchestration.dto.inbound.shippingInfo.ShippingInfoRequest(99.0, "PREPAID", "COLLECT",
				"WH01", "R", "SHIP-001", "NONE", "UPS", "FRX", List.of(item));
		var oleResponse = new ShippingInfoResponse(
				true, List.of(), List.of(), List.of());

		doReturn(oleResponse).when(apiClient).post(any(), any(), any(), any());

		com.jlg.orchestration.dto.inbound.shippingInfo.ShippingInfoResponse response =
				shippingService.getShippingInfo(request, "CUST-001");

		assertNotNull(response);
		assertTrue(response.freeFreightEligible());
	}

	@Test
	void getShippingInfo_sendsRequestToShippingInfoEndpoint() {
		var request = new com.jlg.orchestration.dto.inbound.shippingInfo.ShippingInfoRequest(0.0, null, null, null, null, "SHIP-001", null, null, null, List.of());
		var oleResponse = new ShippingInfoResponse(false, null, null, null);

		doReturn(oleResponse).when(apiClient).post(any(), any(), any(), any());

		shippingService.getShippingInfo(request, "CUST-001");

		verify(apiClient).post(eq(BASE_URL), eq("shipping-info"), any(), eq(OLE_RESPONSE_CLASS));
	}

	@Test
	void getShippingInfo_mapsRequestFieldsToOleNames() {
		var request = new com.jlg.orchestration.dto.inbound.shippingInfo.ShippingInfoRequest(50.0, "PARCEL_TERM", "TRUCK_TERM",
				"WAREHOUSE_1", "SALES_TYPE", "SHIP-002", "INSTRUCTION", "PARCEL_CODE", "TRUCK_CODE",
				List.of());
		var oleResponse = new ShippingInfoResponse(false, null, null, null);

		doReturn(oleResponse).when(apiClient).post(any(), any(), any(), any());

		ArgumentCaptor<ShippingInfoRequest> captor =
				ArgumentCaptor.forClass(ShippingInfoRequest.class);

		shippingService.getShippingInfo(request, "CUST-002");

		verify(apiClient).post(any(), any(), captor.capture(), any());

		var oleRequest = captor.getValue();
		assertEquals("CUST-002", oleRequest.customerNumber());
		assertEquals("PARCEL_TERM", oleRequest.freightTerm1());
		assertEquals("TRUCK_TERM", oleRequest.freightTerm2());
		assertEquals("WAREHOUSE_1", oleRequest.primaryWarehouse());
		assertEquals("PARCEL_CODE", oleRequest.shipviaCode1());
		assertEquals("TRUCK_CODE", oleRequest.shipviaCode2());
	}

	@Test
	void getShippingInfo_emptyOleBody_returnsDefaultResponse() {
		var request = new com.jlg.orchestration.dto.inbound.shippingInfo.ShippingInfoRequest(0.0, null, null, null, null, "SHIP-001", null, null, null, List.of());

		doReturn(null).when(apiClient).post(any(), any(), any(), any());

		var response = shippingService.getShippingInfo(request, "CUST-001");

		assertNotNull(response);
		assertFalse(response.freeFreightEligible());
		assertEquals(List.of(), response.freightTypes());
		assertEquals(List.of(), response.salesTypes());
		assertEquals(List.of(), response.shippingInstructions());
	}

	@Test
	void getShippingInfo_propagatesOutboundApiException() {
		var request = new com.jlg.orchestration.dto.inbound.shippingInfo.ShippingInfoRequest(0.0, null, null, null, null, "SHIP-001", null, null, null, List.of());
		org.mockito.Mockito.doThrow(new OutboundApiException("upstream error", 503))
				.when(apiClient).post(any(), any(), any(), any());

		assertThrows(OutboundApiException.class, () -> shippingService.getShippingInfo(request, "CUST-001"));
	}
}
