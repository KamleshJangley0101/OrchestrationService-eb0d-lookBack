package com.jlg.orchestration.mapper.orderSubmit;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import com.jlg.orchestration.dto.inbound.orderSubmit.OrderSubmitRequest;

/**
 * MapStruct mapper that translates the client-facing {@link OrderSubmitRequest} into the OLE
 * order submit request.
 * <ul>
 *   <li>Client field names are mapped to OLE's names (e.g. {@code primaryShipViaCode -> shipViaCode},
 *       {@code itemDetails -> orderDetails}).</li>
 *   <li>Numbers and booleans are sent as strings, which is the format OLE requires.</li>
 *   <li>{@code customerNumber} comes from the inbound {@code X-Customer-Number} header.</li>
 *   <li>Fields no longer in the client contract are sent empty: {@code specialCharges} as an
 *       empty list and {@code purchaseType} as null.</li>
 * </ul>
 */
@Mapper
public interface OrderSubmitRequestMapper {

	@Mapping(target = "customerNumber", source = "customerNumber")
	@Mapping(target = "purchaseType", ignore = true)
	@Mapping(target = "freight", source = "request.primaryFreightBillingMethod")
	@Mapping(target = "shipViaCode", source = "request.primaryShipViaCode")
	@Mapping(target = "shipViaAccount", source = "request.primaryShipViaCollectAccount")
	@Mapping(target = "incoTerm", source = "request.primaryIncoterm")
	@Mapping(target = "namedPlace1", source = "request.primaryNamedPlace")
	@Mapping(target = "broker", source = "request.primaryBrokerCode")
	@Mapping(target = "deliveryMethod", source = "request.primaryDeliveryMethod")
	@Mapping(target = "freight2", source = "request.secondaryFreightBillingMethod")
	@Mapping(target = "shipVia2", source = "request.secondaryShipViaCode")
	@Mapping(target = "shipViaCC2", source = "request.secondaryShipViaCollectAccount")
	@Mapping(target = "incoTerm2", source = "request.secondaryIncoterm")
	@Mapping(target = "namedPlace2", source = "request.secondaryNamedPlace")
	@Mapping(target = "broker2", source = "request.secondaryBrokerCode")
	@Mapping(target = "deliveryMethod2", source = "request.secondaryDeliveryMethod")
	@Mapping(target = "orderDetails", source = "request.itemDetails")
	@Mapping(target = "specialCharges", expression = "java(java.util.List.of())")
	com.jlg.orchestration.dto.outbound.orderSubmit.OrderSubmitRequest toOleRequest(OrderSubmitRequest request, String customerNumber);

	@Mapping(target = "lineSequenceNumber", source = "sequenceNumber")
	@Mapping(target = "orderQuantity", source = "quantity")
	@Mapping(target = "warehouse", source = "warehouseId")
	com.jlg.orchestration.dto.outbound.orderSubmit.OrderSubmitRequest.OrderDetail toOleOrderDetail(
			OrderSubmitRequest.ItemDetail itemDetail);
}

