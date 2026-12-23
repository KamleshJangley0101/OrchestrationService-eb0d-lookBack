package com.jlg.orchestration.mapper.orderDetail;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.jlg.orchestration.dto.outbound.orderDetail.OrderDetailSamples;

class OrderDetailResponseMapperTest {

	private final OrderDetailResponseMapper mapper = Mappers.getMapper(OrderDetailResponseMapper.class);

	// Checks the top-level fields from the OLE, including the primary/secondary renames
	// and the freightQuote fields moved up to the top level.
	@Test
	void mapsHeaderFieldsFromSample() {
		var client = mapper.toClientResponse(OrderDetailSamples.oleSample());

		assertThat(client.salesType()).isEqualTo("S11");
		assertThat(client.salesTypeText()).isEqualTo("CONVENTIONAL ORDER");
		assertThat(client.orderId()).isEqualTo("e22619760");
        assertThat(client.orderStatus()).isEqualTo("OPEN");
		assertThat(client.storeId()).isEqualTo("2342");
		assertThat(client.user()).isEqualTo("customer-user");
		assertThat(client.shipWarehouse()).isEqualTo("401");
		assertThat(client.shipToNumber()).isEqualTo("00014097");
		assertThat(client.poNumber()).isEqualTo("TEST");
		assertThat(client.shippingInstruction()).isEqualTo("PARTIAL & B/O");
		assertThat(client.primaryFreightBillingMethod()).isEqualTo("P");
		assertThat(client.primaryShipViaCode()).isEqualTo("01");
		assertThat(client.primaryDeliveryMethod()).isEqualTo("GROUND");
		assertThat(client.secondaryFreightBillingMethod()).isEqualTo("P");
		assertThat(client.secondaryShipViaCode()).isEqualTo("28");
		assertThat(client.secondaryDeliveryMethod()).isEqualTo("BEST WAY*");
		assertThat(client.totalQuotedFreightAmount()).isEqualTo(0.0);
		assertThat(client.freightQuotedOrder()).isFalse();
	}

    @Test
    void mapShipmentStatus50ToClosed(){
        var oleResponse = OrderDetailSamples.read("""
                {
                "shipments": [
                {"status": "50"}
                ]
                }
                """);
        var client = mapper.toClientResponse(oleResponse);

        assertThat(client.orderStatus()).isEqualTo("CLOSED");
    }

	// Checks that OLE's order date is converted to ISO 8601 (yyyy-MM-dd'T'HH:mm:ssXXX).
	@Test
	void reformatsOrderDate() {
		var client = mapper.toClientResponse(OrderDetailSamples.oleSample());

		assertThat(client.orderDate()).isEqualTo("2026-09-28T00:00:00-05:00");
	}

	// Checks that required fields OLE doesn't send (sellWarehouse, listPrice) get their type's default value.
	@Test
	void requiredFieldsMissingFromOle_areDefaulted() {
		var client = mapper.toClientResponse(OrderDetailSamples.oleSample());

		assertThat(client.sellWarehouse()).isEmpty();
		assertThat(client.itemDetails().get(0).listPrice()).isEqualTo(0.0);
	}

	// Checks that optional fields OLE doesn't send stay null, so they're left out of the JSON.
	@Test
	void optionalFieldsMissingFromOle_areNull() {
		var client = mapper.toClientResponse(OrderDetailSamples.oleSample());

		assertThat(client.comOrderNumber()).isNull();
		assertThat(client.refNumber()).isNull();
		assertThat(client.primaryShipViaCollectAccount()).isNull();
		assertThat(client.primaryIncoterm()).isNull();
		assertThat(client.primaryBrokerCode()).isNull();
		assertThat(client.secondaryShipViaCollectAccount()).isNull();
		assertThat(client.secondaryIncoterm()).isNull();
		assertThat(client.secondaryBrokerCode()).isNull();
		assertThat(client.itemDetails().get(0).namedPlace()).isNull();
	}

	// Checks that OLE's orderDetails line is mapped into itemDetails.
	@Test
	void mapsItemDetailsFromSample() {
		var item = mapper.toClientResponse(OrderDetailSamples.oleSample()).itemDetails().get(0);

		assertThat(item.sequenceNumber()).isEqualTo(1);
		assertThat(item.itemNumber()).isEqualTo("0060023");
		assertThat(item.itemDescription()).isEqualTo("ACTUATOR, ADECO");
		assertThat(item.quantity()).isEqualTo(1);
		assertThat(item.warehouse()).isEqualTo("222");
		assertThat(item.unitPrice()).isEqualTo(846.65);
		assertThat(item.totalPrice()).isEqualTo(846.65);
		assertThat(item.freightBillingMethod()).isEqualTo("P");
		assertThat(item.shipViaCode()).isEqualTo("01");
		assertThat(item.deliveryMethod()).isEqualTo("GROUND");
	}

	// Checks the shipping address: postalCode becomes zipCode
	@Test
	void mapsShippingAddress_postalCodeToZipCode_andDropsCustomerName() {
		var address = mapper.toClientResponse(OrderDetailSamples.oleSample()).shippingAddress();

		assertThat(address.address1()).isEqualTo("2410 FM 523");
		assertThat(address.city()).isEqualTo("OYSTER CREEK");
		assertThat(address.state()).isEqualTo("TX");
		assertThat(address.country()).isEqualTo("US");
		assertThat(address.zipCode()).isEqualTo("77541");
		assertThat(address.firstName()).isNull();
		assertThat(address.lastName()).isNull();
	}

	// Checks that arrays OLE sends as [] stay empty lists in the client response.
	@Test
	void emptyArraysStayEmpty() {
		var client = mapper.toClientResponse(OrderDetailSamples.oleSample());

		assertThat(client.shipments()).isEmpty();
	}

	// Checks the top-level fields that are empty in the sample: collect account, incoterm and broker
	// for primary and secondary, plus a non-zero freight quote.
	@Test
	void mapsPrimaryAndSecondaryCollectAccountIncotermAndBroker() {
		var client = mapper.toClientResponse(OrderDetailSamples.olePopulatedArrays());

		assertThat(client.primaryShipViaCollectAccount()).isEqualTo("HFLAS");
		assertThat(client.primaryIncoterm()).isEqualTo("DAP");
		assertThat(client.primaryBrokerCode()).isEqualTo("BRK1");
		assertThat(client.secondaryShipViaCollectAccount()).isEqualTo("HDKAH");
		assertThat(client.secondaryIncoterm()).isEqualTo("FCA");
		assertThat(client.secondaryBrokerCode()).isEqualTo("BRK2");
		assertThat(client.totalQuotedFreightAmount()).isEqualTo(13.43);
		assertThat(client.freightQuotedOrder()).isTrue();
	}

	// Checks every renamed field on an item line (e.g. lineSequenceNumber -> sequenceNumber,
	// freightCode -> freightBillingMethod) and the optional fields when OLE does send them.
	@Test
	void mapsItemDetailRenames() {
		var item = mapper.toClientResponse(OrderDetailSamples.olePopulatedArrays()).itemDetails().get(0);

		assertThat(item.sequenceNumber()).isEqualTo(2);
		assertThat(item.quantity()).isEqualTo(3);
		assertThat(item.listPrice()).isEqualTo(150.00);
		assertThat(item.freightBillingMethod()).isEqualTo("C");
		assertThat(item.shipViaCollectAccount()).isEqualTo("ACC-1");
		assertThat(item.incoterm()).isEqualTo("EXW");
		assertThat(item.brokerCode()).isEqualTo("BRK3");
		assertThat(item.namedPlace()).isEqualTo("Dallas");
		assertThat(item.industryItemNumber()).isEqualTo("IND-1");
		assertThat(item.customerItemNumber()).isEqualTo("CUS-1");
	}
	// Checks that top-level specialCharges is not in the client JSON,
	// while shipment-level specialCharges is still included.
	@Test
	void topLevelSpecialChargesNotInClientResponse () {
		var json = new ObjectMapper().valueToTree(mapper.toClientResponse(OrderDetailSamples.olePopulatedArrays()));

		assertThat(json.has("specialCharges")).isFalse();
		assertThat(json.path("shipments").get(0).has("specialCharges")).isTrue();
	}

	// Checks a shipment and its nested arrays: shipSeq -> sequenceNumber, details -> itemDetails,
	// and id -> chargeId on the shipment's special charges.
	@Test
	void mapsShipmentsWithNestedItemDetailsAndSpecialCharges() {
		var shipment = mapper.toClientResponse(OrderDetailSamples.olePopulatedArrays()).shipments().get(0);

		assertThat(shipment.sequenceNumber()).isEqualTo(1);
		assertThat(shipment.invoiceNumber()).isEqualTo("INV-1");
		assertThat(shipment.invoiceSequence()).isEqualTo("01");
		assertThat(shipment.shipmentDate()).isEqualTo("2026-09-29");
		assertThat(shipment.trackingNumber()).isEqualTo("1Z999");
		assertThat(shipment.invoiceAmount()).isEqualTo(846.65);
		assertThat(shipment.freightBillingMethod()).isEqualTo("P");
		assertThat(shipment.brokerCode()).isEqualTo("BRK4");
		assertThat(shipment.comments()).isEqualTo("Left at dock");

		var item = shipment.itemDetails().get(0);
		assertThat(item.sequenceNumber()).isEqualTo(1);
		assertThat(item.itemNumber()).isEqualTo("0060023");
		assertThat(item.listPrice()).isEqualTo(900.00);
		assertThat(item.quantity()).isEqualTo(1);
		assertThat(item.taxAmount()).isEqualTo(1.5);
		assertThat(item.taxRate()).isEqualTo(0.07);

		var charge = shipment.specialCharges().get(0);
		assertThat(charge.sequenceNumber()).isEqualTo(1);
		assertThat(charge.invoiceNumber()).isEqualTo("INV-1");
		assertThat(charge.chargeId()).isEqualTo("FRT");
		assertThat(charge.amount()).isEqualTo(12.5);
		assertThat(charge.description()).isEqualTo("Freight");
	}

	// Checks an empty OLE response ({}): every required field gets its default value
	// and every optional field stays null.
	@Test
	void emptyOleResponse_defaultsRequiredFieldsAndLeavesOptionalNull() {
		var client = mapper.toClientResponse(OrderDetailSamples.read("{}"));

		assertThat(client.salesType()).isEmpty();
		assertThat(client.salesTypeText()).isEmpty();
		assertThat(client.orderDate()).isEmpty();
		assertThat(client.orderId()).isEmpty();
		assertThat(client.sellWarehouse()).isEmpty();
		assertThat(client.shipWarehouse()).isEmpty();
		assertThat(client.shipToNumber()).isEmpty();
		assertThat(client.poNumber()).isEmpty();
		assertThat(client.shippingInstruction()).isEmpty();
		assertThat(client.itemDetails()).isEmpty();
		assertThat(client.totalQuotedFreightAmount()).isEqualTo(0.0);
		assertThat(client.freightQuotedOrder()).isFalse();
		assertThat(client.storeId()).isNull();
		assertThat(client.shipments()).isNull();
		assertThat(client.shippingAddress()).isNull();
	}

	// Checks that required fields inside nested objects get defaults when the object is present but empty,
	// while optional fields inside them stay null.
	@Test
	void requiredFieldsInsidePresentObjects_areDefaulted() {
		var client = mapper.toClientResponse(OrderDetailSamples.read("""
				{
				  "orderDetails": [ {} ],
				  "specialCharges": [ {} ],
				  "shipments": [ { "details": [ {} ], "specialCharges": [ {} ] } ],
				  "shippingAddress": {}
				}"""));

		var item = client.itemDetails().get(0);
		assertThat(item.itemNumber()).isEmpty();
		assertThat(item.freightBillingMethod()).isEmpty();
		assertThat(item.shipViaCode()).isEmpty();
		assertThat(item.itemDescription()).isNull();

		var shipment = client.shipments().get(0);
		assertThat(shipment.itemDetails().get(0).itemNumber()).isEmpty();
		assertThat(shipment.specialCharges().get(0).chargeId()).isEmpty();
		assertThat(shipment.invoiceNumber()).isNull();

		var address = client.shippingAddress();
		assertThat(address.address1()).isEmpty();
		assertThat(address.city()).isEmpty();
		assertThat(address.state()).isEmpty();
		assertThat(address.country()).isEmpty();
		assertThat(address.zipCode()).isNull();
	}

	// Checks that a null OLE response maps to null instead of throwing.
	@Test
	void nullResponseMapsToNull() {
		assertThat(mapper.toClientResponse(null)).isNull();
	}

	// Checks that an order date without fractional seconds is still converted.
	@Test
	void toOrderDate_withoutFraction_isReformatted() {
		assertThat(mapper.toOrderDate("2026-09-28 13:45:10-05:00")).isEqualTo("2026-09-28T13:45:10-05:00");
	}

	// Checks that a zero offset (+00:00) is written as Z.
	@Test
	void toOrderDate_utcOffset_usesZ() {
		assertThat(mapper.toOrderDate("2026-09-28 13:45:10.123+00:00")).isEqualTo("2026-09-28T13:45:10Z");
	}

	// Checks that a date in an unexpected format is passed through unchanged instead of failing the request.
	@Test
	void toOrderDate_unparseable_isPassedThrough() {
		assertThat(mapper.toOrderDate("28/09/2026")).isEqualTo("28/09/2026");
	}

	// Checks that a null or blank date returns null; the client DTO then defaults it to "".
	@Test
	void toOrderDate_nullOrBlank_returnsNull() {
		assertThat(mapper.toOrderDate(null)).isNull();
		assertThat(mapper.toOrderDate("  ")).isNull();
	}

    // Verifies that source status 50 maps to CLOSED.
    @Test
    void mapOrderStatus_whenStatusIs50_returnClosed(){
        assertThat(mapper.mapOrderStatus("50")).isEqualTo("CLOSED");
    }

    // Verifies that any source status other than 50 maps to OPEN.
    @Test
    void mapsShipmentStatusFallbackToOpenThroughResponseMapping(){
        String[] payloads = {
                """
        {"shipments": [{"status": "40"}]}
        """,
        """
        {"shipments":[{"status":null}]}
        """,
                """
                {"shipments": [{"status": ""}]}
        """,
                """
                {"shipments": []}
                """,
                """
{}
"""

        };
        for(String json:payloads){
            var oleResponse = OrderDetailSamples.read(json);
            var client = mapper.toClientResponse(oleResponse);
            assertThat(client.orderStatus()).isEqualTo("OPEN");
        }
    }
    @Test
    void mapStatusFromFirstShipmentWhenItIs50(){
        var response = OrderDetailSamples.read("""
                {"shipments": [{"status": "50"},{"status": "40"}]}""");

        assertThat(mapper.toClientResponse(response).orderStatus()).isEqualTo("CLOSED");
    }

    @Test
    void mapStatusFromFirstShipmentWhenItIsNot50(){
        var response = OrderDetailSamples.read("""
                {"shipments": [{"status": "40"},{"status": "50"}]}""");

        assertThat(mapper.toClientResponse(response).orderStatus()).isEqualTo("OPEN");
    }

	@Test
	void mapsOrderCommentsWhenPresentAndOmitsWhenNull() throws Exception {
		var withComments = mapper.toClientResponse(OrderDetailSamples.read("""
				{"orderComments": "Deliver to dock 3"}"""));
		assertThat(withComments.orderComments()).isEqualTo("Deliver to dock 3");

		var withoutComments = mapper.toClientResponse(OrderDetailSamples.read("{}"));
		assertThat(withoutComments.orderComments()).isNull();
		var json = new ObjectMapper().valueToTree(withoutComments);
		assertThat(json.has("orderComments")).isFalse();
	}

}
