package com.jlg.orchestration.mapper;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

import com.jlg.orchestration.dto.outbound.shippingInfo.ShippingInfoResponse;
import com.jlg.orchestration.mapper.shipping.ShippingInfoResponseMapper;

class ShippingInfoResponseMapperTest {

	private final ShippingInfoResponseMapper mapper = Mappers.getMapper(ShippingInfoResponseMapper.class);

	@Test
	void toClientResponse_nullInputReturnsNull() {
		assertNull(mapper.toClientResponse(null));
	}

	@Test
	void toClientResponse_mapsFreeFreightEligible() {
		var oleResponse = new ShippingInfoResponse(true, null, null, null);

		var response = mapper.toClientResponse(oleResponse);

		assertTrue(response.freeFreightEligible());
	}

	@Test
	void toClientResponse_nullRequiredListsDefaultToEmpty() {
		var oleResponse = new ShippingInfoResponse(false, null, null, null);

		var response = mapper.toClientResponse(oleResponse);

		assertEquals(List.of(), response.freightTypes());
		assertEquals(List.of(), response.salesTypes());
		assertEquals(List.of(), response.shippingInstructions());
	}

	@Test
	void toClientResponse_mapsSalesTypes() {
		var salesType = new ShippingInfoResponse.SalesType("R", "Retail");
		var oleResponse = new ShippingInfoResponse(false, List.of(salesType), null, null);

		var response = mapper.toClientResponse(oleResponse);

		assertNotNull(response.salesTypes());
		assertEquals(1, response.salesTypes().size());
		assertEquals("R", response.salesTypes().get(0).code());
		assertEquals("Retail", response.salesTypes().get(0).description());
	}

	@Test
	void toClientResponse_mapsShippingInstructions() {
		var instruction = new ShippingInfoResponse.ShippingInstruction("NONE", "No instruction");
		var oleResponse = new ShippingInfoResponse(false, null, List.of(instruction), null);

		var response = mapper.toClientResponse(oleResponse);

		assertNotNull(response.shippingInstructions());
		assertEquals(1, response.shippingInstructions().size());
		assertEquals("NONE", response.shippingInstructions().get(0).code());
	}

	@Test
	void toClientFreightType_mapsFreightTermsToFreightBillingMethods() {
		// freightTerms in OLE → freightBillingMethods in client DTO
		var freightTerm = new ShippingInfoResponse.FreightTerm("PP", "Prepaid");
		var oleFreightType = new ShippingInfoResponse.FreightType(
				true, false, "GROUND", null, "PARCEL", false, false, 0.0,
				null, null, List.of(freightTerm), null, null);

		var clientFreightType = mapper.toClientFreightType(oleFreightType);

		assertNotNull(clientFreightType.freightBillingMethods());
		assertEquals(1, clientFreightType.freightBillingMethods().size());
		assertEquals("PP", clientFreightType.freightBillingMethods().get(0).code());
		assertEquals("Prepaid", clientFreightType.freightBillingMethods().get(0).description());
	}

	@Test
	void toClientFreightType_mapsFreightTermToFreightBillingMethod() {
		// freightTerm (singular) in OLE → freightBillingMethod in client DTO
		var oleFreightType = new ShippingInfoResponse.FreightType(
				false, false, "AIR", "TRUCK", "PARCEL", false, false, 0.0, null, null, List.of(), null, null);

		var clientFreightType = mapper.toClientFreightType(oleFreightType);

		assertEquals("TRUCK", clientFreightType.freightBillingMethod());
	}

	@Test
	void toClientFreightType_renamesIncoTermsAndIncoTermRequired() {
		var incoTerm = new ShippingInfoResponse.IncoTerm("CPT", "Carriage Paid To (CPT)");
		var oleFreightType = new ShippingInfoResponse.FreightType(
				false, true, "Parcel", "P", "Primary", true, false, 0.0,
				null, null, null, List.of(incoTerm), null);

		var clientFreightType = mapper.toClientFreightType(oleFreightType);

		assertTrue(clientFreightType.incotermRequired());
		assertTrue(clientFreightType.brokerRequired());
		assertNotNull(clientFreightType.incoterms());
		assertEquals("CPT", clientFreightType.incoterms().get(0).code());
		assertEquals("Carriage Paid To (CPT)", clientFreightType.incoterms().get(0).description());
	}

	@Test
	void toClientFreightType_mapsItemDetailsRenamingQtyOrderedToQuantity() {
		var item = new ShippingInfoResponse.ItemDetail("1001091125", 3, 2);
		var oleFreightType = new ShippingInfoResponse.FreightType(
				false, false, "Truck", "P", "Secondary", false, false, 0.0,
				List.of(item), null, null, null, null);

		var clientFreightType = mapper.toClientFreightType(oleFreightType);

		assertEquals(1, clientFreightType.itemDetails().size());
		assertEquals("1001091125", clientFreightType.itemDetails().get(0).itemNumber());
		assertEquals(3, clientFreightType.itemDetails().get(0).qtyAvailable());
		assertEquals(2, clientFreightType.itemDetails().get(0).quantity());
	}

	@Test
	void toClientFreightType_mapsFreightQuoteFields() {
		var oleFreightType = new ShippingInfoResponse.FreightType(
				false, false, "Truck", "P", "Primary", false, true, 125.75,
				null, null, null, null, null);

		var clientFreightType = mapper.toClientFreightType(oleFreightType);

		assertTrue(clientFreightType.freightQuotePercentage());
		assertEquals(125.75, clientFreightType.freightQuoteAmount());
	}

	@Test
	void toClientFreightType_defaultsRequiredFieldsAndKeepsOptionalListsNull() {
		var oleFreightType = new ShippingInfoResponse.FreightType(
				false, false, null, null, null, false, false, 0.0, null, null, null, null, null);

		var clientFreightType = mapper.toClientFreightType(oleFreightType);

		assertEquals("", clientFreightType.freightShippingMethod());
		assertEquals("", clientFreightType.freightBillingMethod());
		assertEquals("", clientFreightType.freightType());
		assertFalse(clientFreightType.incotermRequired());
		assertFalse(clientFreightType.freightQuotePercentage());
		assertEquals(0.0, clientFreightType.freightQuoteAmount());
		assertEquals(List.of(), clientFreightType.itemDetails());
		assertEquals(List.of(), clientFreightType.shippingOptions());
		assertNull(clientFreightType.brokers());
		assertNull(clientFreightType.freightBillingMethods());
		assertNull(clientFreightType.incoterms());
	}

	@Test
	void toClientFreightBillingMethod_mapsFromFreightTerm() {
		var freightTerm = new ShippingInfoResponse.FreightTerm("CC", "Collect");

		var billingMethod = mapper.toClientFreightBillingMethod(freightTerm);

		assertEquals("CC", billingMethod.code());
		assertEquals("Collect", billingMethod.description());
	}

	@Test
	void toClientShippingOption_mapsAllFields() {
		var oleOption = new ShippingInfoResponse.ShippingOption(
				"UPS", "ACC-123", true, "Ground", true, 12.50, true, "GROUND", "UPS_GND");

		var clientOption = mapper.toClientShippingOption(oleOption);

		assertEquals("UPS", clientOption.carrier());
		assertEquals("ACC-123", clientOption.collectAccountNumber());
		assertTrue(clientOption.isDefault());
		assertEquals("Ground", clientOption.description());
		assertTrue(clientOption.enable());
		assertEquals(12.50, clientOption.freightQuoteAmount());
		assertTrue(clientOption.freightQuotedOrder());
		assertEquals("GROUND", clientOption.serviceLevel());
		assertEquals("UPS_GND", clientOption.shipViaCode());
	}

	@Test
	void toClientShippingOption_defaultsRequiredStringsAndKeepsOptionalNull() {
		var oleOption = new ShippingInfoResponse.ShippingOption(
				null, null, false, null, false, null, false, null, null);

		var clientOption = mapper.toClientShippingOption(oleOption);

		assertEquals("", clientOption.description());
		assertEquals("", clientOption.shipViaCode());
		assertFalse(clientOption.freightQuotedOrder());
		assertNull(clientOption.carrier());
		assertNull(clientOption.freightQuoteAmount());
		assertNull(clientOption.serviceLevel());
		assertNull(clientOption.collectAccountNumber());
	}
}
