package com.jlg.orchestration.mapper.shipping;

import com.jlg.orchestration.dto.outbound.shippingInfo.ShippingInfoRequest;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

/**
 * MapStruct mapper that translates the client-facing {@link com.jlg.orchestration.dto.inbound.shippingInfo.ShippingInfoRequest}
 * into the OLE API request format, renaming fields to match OLE naming conventions.
 */
@Mapper
public interface ShippingInfoRequestMapper {

	/**
	 * Maps a client shipping-info request to the OLE API request format.
	 *
	 * @param request        client-facing request
	 * @param customerNumber value of the inbound {@code X-Customer-Number} header
	 * @return OLE-formatted request ready to send to the downstream service
	 */
	@Mapping(target = "customerNumber", source = "customerNumber")
	@Mapping(source = "request.primaryFreightBillingMethod",   target = "freightTerm1")
	@Mapping(source = "request.secondaryFreightBillingMethod", target = "freightTerm2")
	@Mapping(source = "request.primaryShipViaCode",            target = "shipviaCode1")
	@Mapping(source = "request.secondaryShipViaCode",          target = "shipviaCode2")
	ShippingInfoRequest toOleRequest(com.jlg.orchestration.dto.inbound.shippingInfo.ShippingInfoRequest request,
			String customerNumber);

	/**
	 * Maps a client line-item to the OLE item-detail format.
	 * OLE-only fields ({@code comment}, {@code netItem}) are omitted and left at their default values.
	 *
	 * @param item client line-item
	 * @return OLE item detail
	 */
	@Mapping(source = "quantity", target = "qtyOrdered")
	@Mapping(target = "comment",  ignore = true)
	@Mapping(target = "netItem",  ignore = true)
	ShippingInfoRequest.ItemDetail toOleItemDetail(
			com.jlg.orchestration.dto.inbound.shippingInfo.ShippingInfoRequest.ItemDetail item);
}
