package com.jlg.orchestration.mapper.orderDetail;

import java.time.OffsetDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeFormatterBuilder;
import java.time.format.DateTimeParseException;
import java.time.temporal.ChronoField;
import java.util.List;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.Named;

import com.jlg.orchestration.dto.outbound.orderDetail.OrderDetailResponse;

/**
 * MapStruct mapper that translates the OLE API {@link OrderDetailResponse}
 * into the client-facing response format.
 */
@Mapper
public interface OrderDetailResponseMapper {

	/** OLE order date format, e.g. {@code 2026-09-28 00:00:00.00000-05:00} (fraction optional). */
	DateTimeFormatter OLE_ORDER_DATE = new DateTimeFormatterBuilder()
			.appendPattern("uuuu-MM-dd HH:mm:ss")
			.optionalStart().appendFraction(ChronoField.NANO_OF_SECOND, 0, 9, true).optionalEnd()
			.appendPattern("XXX")
			.toFormatter();

	/** Client order date format, e.g. {@code 2026-09-28T00:00:00-05:00}. */
	DateTimeFormatter CLIENT_ORDER_DATE = DateTimeFormatter.ofPattern("uuuu-MM-dd'T'HH:mm:ssXXX");

	@Mapping(source = "orderNumber", target = "orderId")
    @Mapping(source = "shipments", target = "orderStatus", qualifiedByName = "mapShipmentStatus")
	@Mapping(source = "orderDate", target = "orderDate", qualifiedByName = "toOrderDate")
	@Mapping(source = "freight", target = "primaryFreightBillingMethod")
	@Mapping(source = "shipViaCode", target = "primaryShipViaCode")
	@Mapping(source = "shipViaAccount", target = "primaryShipViaCollectAccount")
	@Mapping(source = "incoTerm", target = "primaryIncoterm")
	@Mapping(source = "broker", target = "primaryBrokerCode")
	@Mapping(source = "deliveryMethod", target = "primaryDeliveryMethod")
	@Mapping(source = "freight2", target = "secondaryFreightBillingMethod")
	@Mapping(source = "shipVia2", target = "secondaryShipViaCode")
	@Mapping(source = "shipViaCC2", target = "secondaryShipViaCollectAccount")
	@Mapping(source = "incoTerm2", target = "secondaryIncoterm")
	@Mapping(source = "broker2", target = "secondaryBrokerCode")
	@Mapping(source = "deliveryMethod2", target = "secondaryDeliveryMethod")
	@Mapping(source = "freightQuote.totalQuotedFreightAmount", target = "totalQuotedFreightAmount")
	@Mapping(source = "freightQuote.freightQuotedOrder", target = "freightQuotedOrder")
	@Mapping(source = "orderDetails", target = "itemDetails")
	com.jlg.orchestration.dto.inbound.orderDetail.OrderDetailResponse toClientResponse(
			OrderDetailResponse response);

	@Mapping(source = "lineSequenceNumber", target = "sequenceNumber")
	@Mapping(source = "orderQuantity", target = "quantity")
	@Mapping(source = "freightCode", target = "freightBillingMethod")
	@Mapping(source = "shipViaAccount", target = "shipViaCollectAccount")
	@Mapping(source = "incoTerm", target = "incoterm")
	@Mapping(source = "broker", target = "brokerCode")
	com.jlg.orchestration.dto.inbound.orderDetail.OrderDetailResponse.ItemDetail toClientItemDetail(
			OrderDetailResponse.OrderDetail orderDetail);

    @Mapping(source = "shipSeq", target = "sequenceNumber")
	@Mapping(source = "freightCode", target = "freightBillingMethod")
	@Mapping(source = "broker", target = "brokerCode")
	@Mapping(source = "details", target = "itemDetails")
	com.jlg.orchestration.dto.inbound.orderDetail.OrderDetailResponse.Shipment toClientShipment(
			OrderDetailResponse.Shipment shipment);

	com.jlg.orchestration.dto.inbound.orderDetail.OrderDetailResponse.ShipmentItemDetail toClientShipmentItemDetail(
			OrderDetailResponse.ShipmentDetail shipmentDetail);
	
	@Mapping(source = "id", target = "chargeId")
	com.jlg.orchestration.dto.inbound.orderDetail.OrderDetailResponse.ShipmentSpecialCharge toClientShipmentSpecialCharge(
			OrderDetailResponse.ShipmentSpecialCharge shipmentSpecialCharge);

	@Mapping(source = "postalCode", target = "zipCode")
	com.jlg.orchestration.dto.inbound.orderDetail.OrderDetailResponse.ShippingAddress toClientShippingAddress(
			OrderDetailResponse.ShippingAddress shippingAddress);


	/**
	 * Reformats the OLE order date into the client format. Returns {@code null} for a blank
	 * value (the client DTO then defaults it to {@code ""}) and the raw value if it cannot be parsed.
	 */
	@Named("toOrderDate")
	default String toOrderDate(String orderDate) {
		if (orderDate == null || orderDate.isBlank()) {
			return null;
		}
		try {
			return OffsetDateTime.parse(orderDate.trim(), OLE_ORDER_DATE).format(CLIENT_ORDER_DATE);
		} catch (DateTimeParseException ex) {
			return orderDate;
		}
	}
    @Named("mapShipmentStatus")
    default String mapShipmentStatus(List<OrderDetailResponse.Shipment> shipments){
        if(shipments == null || shipments.isEmpty()){ return "OPEN";}
        return "50".equals(shipments.get(0).status()) ? "CLOSED" : "OPEN";
    }
    @Named("mapOrderStatus")
    default String mapOrderStatus(String status){
        return "50".equals(status) ? "CLOSED": "OPEN";
    }
}
