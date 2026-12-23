package com.jlg.orchestration.dto.inbound.orderDetail;

import static java.util.Objects.requireNonNullElse;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonInclude;

/**
 * Client-facing response returned by {@code GET /api/v1/orders/{orderId}}.
 * Required string and list fields are defaulted to {@code ""} / {@code []} in the compact
 * constructors; optional fields that are {@code null} are omitted from the JSON.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record OrderDetailResponse(
	String salesType,
	String salesTypeText,
	String orderDate,
	String orderId,
    String orderStatus,
	String comOrderNumber,
	String refNumber,
	String storeId,
	String user,
	String sellWarehouse,
	String shipWarehouse,
	String shipToNumber,
	String poNumber,
	String shippingInstruction,
	String orderComments,
	String primaryFreightBillingMethod,
	String primaryShipViaCode,
	String primaryShipViaCollectAccount,
	String primaryIncoterm,
	String primaryBrokerCode,
	String primaryDeliveryMethod,
	String secondaryFreightBillingMethod,
	String secondaryShipViaCode,
	String secondaryShipViaCollectAccount,
	String secondaryIncoterm,
	String secondaryBrokerCode,
	String secondaryDeliveryMethod,
	double totalQuotedFreightAmount,
	boolean freightQuotedOrder,
	List<ItemDetail> itemDetails,
	List<Shipment> shipments,
	ShippingAddress shippingAddress) {

	public OrderDetailResponse {
		salesType = requireNonNullElse(salesType, "");
		salesTypeText = requireNonNullElse(salesTypeText, "");
		orderDate = requireNonNullElse(orderDate, "");
		orderId = requireNonNullElse(orderId, "");
		sellWarehouse = requireNonNullElse(sellWarehouse, "");
		shipWarehouse = requireNonNullElse(shipWarehouse, "");
		shipToNumber = requireNonNullElse(shipToNumber, "");
		poNumber = requireNonNullElse(poNumber, "");
		shippingInstruction = requireNonNullElse(shippingInstruction, "");
		itemDetails = requireNonNullElse(itemDetails, List.of());
	}

	@JsonInclude(JsonInclude.Include.NON_NULL)
	public record ItemDetail(
		int sequenceNumber,
		String itemNumber,
		String itemDescription,
		int quantity,
		String warehouse,
		double taxAmount,
		double taxRate,
		String industryItemNumber,
		String customerItemNumber,
		double unitPrice,
		double listPrice,
		double totalPrice,
		String freightBillingMethod,
		String shipViaCode,
		String shipViaCollectAccount,
		String incoterm,
		String brokerCode,
		String deliveryMethod,
		String namedPlace) {

		public ItemDetail {
			itemNumber = requireNonNullElse(itemNumber, "");
			freightBillingMethod = requireNonNullElse(freightBillingMethod, "");
			shipViaCode = requireNonNullElse(shipViaCode, "");
		}
	}

	@JsonInclude(JsonInclude.Include.NON_NULL)
	public record Shipment(
		int sequenceNumber,
		String invoiceNumber,
		String invoiceSequence,
		String shipmentDate,
		String trackingNumber,
		String status,
		String trailer,
		String truckNumber,
		String billOfLading,
		String weight,
		String invoiceDate,
		double invoiceAmount,
		String shipViaCode,
		String freightBillingMethod,
		String incoterm,
		String namedPlace,
		String brokerCode,
		String storeId,
		String sellWarehouse,
		String shipWarehouse,
		String comments,
		List<ShipmentItemDetail> itemDetails,
		List<ShipmentSpecialCharge> specialCharges) {}

	@JsonInclude(JsonInclude.Include.NON_NULL)
	public record ShipmentItemDetail(
		int sequenceNumber,
		String itemNumber,
		double unitPrice,
		double listPrice,
		double totalPrice,
		int quantity,
		double taxAmount,
		double taxRate) {

		public ShipmentItemDetail {
			itemNumber = requireNonNullElse(itemNumber, "");
		}
	}

	@JsonInclude(JsonInclude.Include.NON_NULL)
	public record ShipmentSpecialCharge(
		int sequenceNumber,
		String invoiceNumber,
		String invoiceSequence,
		String chargeId,
		double amount,
		String itemReference,
		double taxAmount,
		double taxRate,
		String description) {

		public ShipmentSpecialCharge {
			chargeId = requireNonNullElse(chargeId, "");
		}
	}

	@JsonInclude(JsonInclude.Include.NON_NULL)
	public record ShippingAddress(
		String firstName,
		String lastName,
		String address1,
		String address2,
		String address3,
		String city,
		String state,
		String country,
		String zipCode) {

		public ShippingAddress {
			address1 = requireNonNullElse(address1, "");
			city = requireNonNullElse(city, "");
			state = requireNonNullElse(state, "");
			country = requireNonNullElse(country, "");
		}
	}
}
