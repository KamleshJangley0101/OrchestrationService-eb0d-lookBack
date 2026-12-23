package com.jlg.orchestration.mapper;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

import com.jlg.orchestration.dto.inbound.shippingInfo.ShippingInfoRequest;
import com.jlg.orchestration.mapper.shipping.ShippingInfoRequestMapper;

class ShippingInfoRequestMapperTest {

	private final ShippingInfoRequestMapper mapper = Mappers.getMapper(ShippingInfoRequestMapper.class);

	@Test
	void toOleRequest_renamesFreightBillingMethodFields() {
		ShippingInfoRequest request = new ShippingInfoRequest(
				0.0, "PARCEL_TERM", "TRUCK_TERM", null, null, "SHIP-001", null, null, null, List.of());

		var oleRequest = mapper.toOleRequest(request, "CUST-001");

		assertEquals("PARCEL_TERM", oleRequest.freightTerm1());
		assertEquals("TRUCK_TERM", oleRequest.freightTerm2());
	}

	@Test
	void toOleRequest_mapsWarehouseAndRenamesShipvia() {
		ShippingInfoRequest request = new ShippingInfoRequest(
				0.0, null, null, "MAIN_WH", null, "SHIP-001", null, "PARCEL_VIA", "TRUCK_VIA", List.of());

		var oleRequest = mapper.toOleRequest(request, "CUST-001");

		assertEquals("MAIN_WH", oleRequest.primaryWarehouse());
		assertEquals("PARCEL_VIA", oleRequest.shipviaCode1());
		assertEquals("TRUCK_VIA", oleRequest.shipviaCode2());
	}

	@Test
	void toOleRequest_copiesPassThroughFieldsAndCustomerNumberFromHeader() {
		ShippingInfoRequest request = new ShippingInfoRequest(
				150.0, null, null, null, "RETAIL", "SHIP-003", "SPECIAL", null, null, List.of());

		var oleRequest = mapper.toOleRequest(request, "CUST-007");

		assertEquals(150.0, oleRequest.cartTotal());
		assertEquals("CUST-007", oleRequest.customerNumber());
		assertEquals("RETAIL", oleRequest.salesType());
		assertEquals("SHIP-003", oleRequest.shipToNumber());
		assertEquals("SPECIAL", oleRequest.shippingInstruction());
	}

	@Test
	void toOleRequest_mapsItemDetailsIncludingPrices() {
		var item = new ShippingInfoRequest.ItemDetail("ITEM-ABC", 8, 4, 25.50, 20.00);
		ShippingInfoRequest request = new ShippingInfoRequest(
				0.0, null, null, null, null, "SHIP-001", null, null, null, List.of(item));

		var oleRequest = mapper.toOleRequest(request, "CUST-001");

		assertNotNull(oleRequest.itemDetails());
		assertEquals(1, oleRequest.itemDetails().size());

		var oleItem = oleRequest.itemDetails().get(0);
		assertEquals("ITEM-ABC", oleItem.itemNumber());
		assertEquals(8, oleItem.qtyAvailable());
		assertEquals(4, oleItem.qtyOrdered());
		assertEquals(25.50, oleItem.listPrice());
		assertEquals(20.00, oleItem.unitPrice());
		assertNull(oleItem.comment());
		assertNull(oleItem.netItem());
	}
}
