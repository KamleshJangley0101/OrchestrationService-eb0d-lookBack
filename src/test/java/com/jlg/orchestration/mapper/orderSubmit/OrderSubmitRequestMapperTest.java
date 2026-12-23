package com.jlg.orchestration.mapper.orderSubmit;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

import com.jlg.orchestration.dto.inbound.orderSubmit.OrderSubmitRequest;
import com.jlg.orchestration.dto.inbound.orderSubmit.OrderSubmitRequest.FreightQuote;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.jlg.orchestration.dto.inbound.orderSubmit.OrderSubmitRequest.ItemDetail;
import com.jlg.orchestration.dto.inbound.orderSubmit.OrderSubmitRequest.UserAction;

class OrderSubmitRequestMapperTest {

	private final OrderSubmitRequestMapper mapper = Mappers.getMapper(OrderSubmitRequestMapper.class);

	private static OrderSubmitRequest fullRequest() {
		return new OrderSubmitRequest(
				"a@b.com", "S11", "20260928", "REF-1", "2342", "user1",
				"401", "00014097", "PO-1", "PARTIAL & B/O",
				"P", "01", "PACC", "DAP", "Dallas", "PBRK", "GROUND",
				"C", "28", "SACC", "FOB", "Austin", "SBRK", "BEST WAY*",
				"Contact", "555-0100", "Deliver to dock 3",
				new FreightQuote(new BigDecimal("12.50"), new BigDecimal("85.00"), true),
				List.of(new ItemDetail(1, "0060023", 3, "222",
						new BigDecimal("0.0"), new BigDecimal("0.0825"),
						new BigDecimal("846.65"), new BigDecimal("1343.89"), new BigDecimal("2539.95"),
						new BigDecimal("50.00"), new BigDecimal("4.13"),
						List.of("CMP-0001", "CMP-0002"),
						List.of(new UserAction("CAMPAIGN", "accepted"), new UserAction("RECALL", "declined")))));
	}

	private static OrderSubmitRequest withCampaignSerialNumbers(List<String> campaignSerialNumbers) {
		var i = fullRequest().itemDetails().get(0);
		return withItem(new ItemDetail(i.sequenceNumber(), i.itemNumber(), i.quantity(), i.warehouseId(),
				i.taxAmount(), i.taxRate(), i.unitPrice(), i.listPrice(),
				i.totalPrice(), i.coreReturnAmount(), i.coreReturnTax(), campaignSerialNumbers, i.userActions()));
	}

	private static OrderSubmitRequest withUserActions(List<UserAction> userActions) {
		var i = fullRequest().itemDetails().get(0);
		return withItem(new ItemDetail(i.sequenceNumber(), i.itemNumber(), i.quantity(), i.warehouseId(),
				i.taxAmount(), i.taxRate(), i.unitPrice(), i.listPrice(),
				i.totalPrice(), i.coreReturnAmount(), i.coreReturnTax(), i.campaignSerialNumbers(), userActions));
	}

	private static OrderSubmitRequest withItem(ItemDetail item) {
		var r = fullRequest();
		return new OrderSubmitRequest(
				r.email(), r.salesType(), r.orderDate(), r.refNumber(), r.storeId(), r.user(),
				r.shipWarehouse(), r.shipToNumber(), r.poNumber(), r.shippingInstruction(),
				r.primaryFreightBillingMethod(), r.primaryShipViaCode(), r.primaryShipViaCollectAccount(),
				r.primaryIncoterm(), r.primaryNamedPlace(), r.primaryBrokerCode(), r.primaryDeliveryMethod(),
				r.secondaryFreightBillingMethod(), r.secondaryShipViaCode(), r.secondaryShipViaCollectAccount(),
				r.secondaryIncoterm(), r.secondaryNamedPlace(), r.secondaryBrokerCode(), r.secondaryDeliveryMethod(),
				r.contactName(), r.contactNumber(), r.orderComments(), r.freightQuote(), List.of(item));
	}

	@Test
	void passesCampaignSerialNumbersThroughInOrder() {
		var line = mapper.toOleRequest(fullRequest(), "1").orderDetails().get(0);
		assertThat(line.campaignSerialNumbers()).containsExactly("CMP-0001", "CMP-0002");
	}

	@Test
	void nullCampaignSerialNumbersStayNull() {
		var line = mapper.toOleRequest(withCampaignSerialNumbers(null), "1").orderDetails().get(0);
		assertThat(line.campaignSerialNumbers()).isNull();
	}

	@Test
	void emptyCampaignSerialNumbersStayEmpty() {
		var line = mapper.toOleRequest(withCampaignSerialNumbers(List.of()), "1").orderDetails().get(0);
		assertThat(line.campaignSerialNumbers()).isNotNull().isEmpty();
	}

	@Test
	void sendsCampaignSerialNumbersToOleAsJsonArrayOfStrings() {
		var json = new ObjectMapper().valueToTree(mapper.toOleRequest(fullRequest(), "1"));
		var serials = json.get("orderDetails").get(0).get("campaignSerialNumbers");
		assertThat(serials.isArray()).isTrue();
		assertThat(serials).hasSize(2);
		assertThat(serials.get(0).isTextual()).isTrue();
		assertThat(serials.get(0).asText()).isEqualTo("CMP-0001");
		assertThat(serials.get(1).asText()).isEqualTo("CMP-0002");
	}

	@Test
	void passesUserActionsThroughInOrder() {
		var actions = mapper.toOleRequest(fullRequest(), "1").orderDetails().get(0).userActions();
		assertThat(actions).hasSize(2);
		assertThat(actions.get(0).consentType()).isEqualTo("CAMPAIGN");
		assertThat(actions.get(0).consentStatus()).isEqualTo("accepted");
		assertThat(actions.get(1).consentType()).isEqualTo("RECALL");
		assertThat(actions.get(1).consentStatus()).isEqualTo("declined");
	}

	@Test
	void nullUserActionsStayNull() {
		var line = mapper.toOleRequest(withUserActions(null), "1").orderDetails().get(0);
		assertThat(line.userActions()).isNull();
	}

	@Test
	void emptyUserActionsStayEmpty() {
		var line = mapper.toOleRequest(withUserActions(List.of()), "1").orderDetails().get(0);
		assertThat(line.userActions()).isNotNull().isEmpty();
	}

	@Test
	void userActionWithNullFieldsMapsToNullFields() {
		var line = mapper.toOleRequest(withUserActions(List.of(new UserAction(null, null))), "1")
				.orderDetails().get(0);
		assertThat(line.userActions()).hasSize(1);
		assertThat(line.userActions().get(0).consentType()).isNull();
		assertThat(line.userActions().get(0).consentStatus()).isNull();
	}

	@Test
	void sendsUserActionsToOleAsJsonArrayOfObjects() {
		var json = new ObjectMapper().valueToTree(mapper.toOleRequest(fullRequest(), "1"));
		var actions = json.get("orderDetails").get(0).get("userActions");
		assertThat(actions.isArray()).isTrue();
		assertThat(actions).hasSize(2);
		assertThat(actions.get(0).isObject()).isTrue();
		assertThat(actions.get(0).get("consentType").asText()).isEqualTo("CAMPAIGN");
		assertThat(actions.get(0).get("consentStatus").asText()).isEqualTo("accepted");
	}

	@Test
	void addsCustomerNumberFromHeader() {
		assertThat(mapper.toOleRequest(fullRequest(), "1001001").customerNumber()).isEqualTo("1001001");
	}

	@Test
	void copiesUnchangedFields() {
		var ole = mapper.toOleRequest(fullRequest(), "1");
		assertThat(ole.email()).isEqualTo("a@b.com");
		assertThat(ole.salesType()).isEqualTo("S11");
		assertThat(ole.poNumber()).isEqualTo("PO-1");
		assertThat(ole.shippingInstruction()).isEqualTo("PARTIAL & B/O");
		assertThat(ole.contactName()).isEqualTo("Contact");
		assertThat(ole.contactNumber()).isEqualTo("555-0100");
	}

	@Test
	void mapsPrimaryShippingFieldsToOleNames() {
		var ole = mapper.toOleRequest(fullRequest(), "1");
		assertThat(ole.freight()).isEqualTo("P");
		assertThat(ole.shipViaCode()).isEqualTo("01");
		assertThat(ole.shipViaAccount()).isEqualTo("PACC");
		assertThat(ole.incoTerm()).isEqualTo("DAP");
		assertThat(ole.namedPlace1()).isEqualTo("Dallas");
		assertThat(ole.broker()).isEqualTo("PBRK");
		assertThat(ole.deliveryMethod()).isEqualTo("GROUND");
	}

	@Test
	void mapsSecondaryShippingFieldsToOleNames() {
		var ole = mapper.toOleRequest(fullRequest(), "1");
		assertThat(ole.freight2()).isEqualTo("C");
		assertThat(ole.shipVia2()).isEqualTo("28");
		assertThat(ole.shipViaCC2()).isEqualTo("SACC");
		assertThat(ole.incoTerm2()).isEqualTo("FOB");
		assertThat(ole.namedPlace2()).isEqualTo("Austin");
		assertThat(ole.broker2()).isEqualTo("SBRK");
		assertThat(ole.deliveryMethod2()).isEqualTo("BEST WAY*");
	}

	@Test
	void convertsFreightQuoteToOleStrings() {
		var freight = mapper.toOleRequest(fullRequest(), "1").freightQuote();
		assertThat(freight.freightTaxAmount()).isEqualTo("12.50");
		assertThat(freight.totalQuotedFreightAmount()).isEqualTo("85.00");
		assertThat(freight.freightQuotedOrder()).isEqualTo("true");
	}

	@Test
	void mapsItemDetailsToOrderDetailsAsStrings() {
		var line = mapper.toOleRequest(fullRequest(), "1").orderDetails().get(0);
		assertThat(line.lineSequenceNumber()).isEqualTo("1");
		assertThat(line.itemNumber()).isEqualTo("0060023");
		assertThat(line.orderQuantity()).isEqualTo("3");
		assertThat(line.warehouse()).isEqualTo("222");
		assertThat(line.taxAmount()).isEqualTo("0.0");
		assertThat(line.taxRate()).isEqualTo("0.0825");
		assertThat(line.unitPrice()).isEqualTo("846.65");
		assertThat(line.listPrice()).isEqualTo("1343.89");
		assertThat(line.totalPrice()).isEqualTo("2539.95");
		assertThat(line.coreReturnAmount()).isEqualTo("50.00");
		assertThat(line.coreReturnTax()).isEqualTo("4.13");
		assertThat(new ObjectMapper().valueToTree(line).has("equipmentSerialNumber")).isFalse();
	}

	// Third-party billing is no longer part of the contract, so no orderTpbs key is sent to OLE.
	@Test
	void doesNotSendOrderTpbsToOle() {
		var json = new ObjectMapper().valueToTree(mapper.toOleRequest(fullRequest(), "1"));
		assertThat(json.has("orderTpbs")).isFalse();
	}

	@Test
	void sendsRemovedFieldsAsEmpty() {
		var ole = mapper.toOleRequest(fullRequest(), "1");
		assertThat(ole.specialCharges()).isEmpty();
		assertThat(ole.purchaseType()).isNull();
	}

	@Test
	void nullNestedValuesAndListsMapToNull() {
		var sparse = new OrderSubmitRequest(
				null, null, null, null, null, null, null, null, null, null,
				null, null, null, null, null, null, null,
				null, null, null, null, null, null, null,
				null, null, null, null, null);
		var ole = mapper.toOleRequest(sparse, null);
		assertThat(ole.customerNumber()).isNull();
		assertThat(ole.freightQuote()).isNull();
		assertThat(ole.orderDetails()).isNull();
		assertThat(ole.specialCharges()).isEmpty();
	}

	@Test
	void nullNumbersMapToNullStrings() {
		var r = fullRequest();
		var sparseLine = new OrderSubmitRequest(
				r.email(), r.salesType(), r.orderDate(), r.refNumber(), r.storeId(), r.user(),
				r.shipWarehouse(), r.shipToNumber(), r.poNumber(), r.shippingInstruction(),
				null, null, null, null, null, null, null,
				null, null, null, null, null, null, null,
				null, null, null,
				new FreightQuote(null, null, null),
				List.of(new ItemDetail(null, null, null, null, null, null, null, null, null, null, null, null, null)));
		var ole = mapper.toOleRequest(sparseLine, "1");
		assertThat(ole.freightQuote().freightQuotedOrder()).isNull();
		assertThat(ole.orderDetails().get(0).orderQuantity()).isNull();
		assertThat(ole.orderDetails().get(0).listPrice()).isNull();
		assertThat(ole.orderDetails().get(0).coreReturnAmount()).isNull();
		assertThat(ole.orderDetails().get(0).coreReturnTax()).isNull();
	}

	@Test
	void nullRequestAndNullCustomerNumberReturnsNull() {
		assertThat(mapper.toOleRequest(null, null)).isNull();
	}

	@Test
	void passesOrderCommentsThroughToOle() {
		assertThat(mapper.toOleRequest(fullRequest(), "1").orderComments()).isEqualTo("Deliver to dock 3");
		var withoutComments = new OrderSubmitRequest(
				null, null, null, null, null, null, null, null, null, null,
				null, null, null, null, null, null, null,
				null, null, null, null, null, null, null,
				null, null, null, null, null);
		assertThat(mapper.toOleRequest(withoutComments, "1").orderComments()).isNull();
	}
}

