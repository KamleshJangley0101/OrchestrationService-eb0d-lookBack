package com.jlg.orchestration.dto.outbound.orderDetail;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * OLE API response from the orderInfoWithReturn endpoint.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record OrderDetailResponse(
	String salesType,
	String salesTypeText,
	String orderDate,
	String orderNumber,
    @JsonProperty("status") String orderStatus,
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
	String freight,
	String shipViaCode,
	String shipViaAccount,
	String incoTerm,
	String broker,
	String deliveryMethod,
	String freight2,
	String shipVia2,
	String shipViaCC2,
	String incoTerm2,
	String broker2,
	String deliveryMethod2,
	FreightQuote freightQuote,
	List<OrderDetail> orderDetails,
	List<Shipment> shipments,
	ShippingAddress shippingAddress) {

	@JsonIgnoreProperties(ignoreUnknown = true)
	public record FreightQuote(
		boolean freightQuotedOrder,
		double totalQuotedFreightAmount) {}

	@JsonIgnoreProperties(ignoreUnknown = true)
	public record OrderDetail(
		int lineSequenceNumber,
		String itemNumber,
		String itemDescription,
		int orderQuantity,
		String warehouse,
		double taxAmount,
		double taxRate,
		String industryItemNumber,
		String customerItemNumber,
		String equipmentSerialNumber,
		double unitPrice,
		double listPrice,
		double totalPrice,
		String freightCode,
		String shipViaCode,
		String shipViaAccount,
		String incoTerm,
		String broker,
		String deliveryMethod,
		String namedPlace) {}

	@JsonIgnoreProperties(ignoreUnknown = true)
	public record Shipment(
		int shipSeq,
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
		String freightCode,
		String incoterm,
		String namedPlace,
		String broker,
		String storeId,
		String sellWarehouse,
		String shipWarehouse,
		String comments,
		List<ShipmentDetail> details,
		List<ShipmentSpecialCharge> specialCharges) {}

	@JsonIgnoreProperties(ignoreUnknown = true)
	public record ShipmentDetail(
		int sequenceNumber,
		String itemNumber,
		double unitPrice,
		double listPrice,
		double totalPrice,
		int quantity,
		double taxAmount,
		double taxRate) {}

	@JsonIgnoreProperties(ignoreUnknown = true)
	public record ShipmentSpecialCharge(
		int sequenceNumber,
		String invoiceNumber,
		String invoiceSequence,
		String id,
		double amount,
		String itemReference,
		double taxAmount,
		double taxRate,
		String description) {}

	@JsonIgnoreProperties(ignoreUnknown = true)
	public record ShippingAddress(
		String firstName,
		String lastName,
		String address1,
		String address2,
		String address3,
		String city,
		String state,
		String country,
		String postalCode) {}
}
