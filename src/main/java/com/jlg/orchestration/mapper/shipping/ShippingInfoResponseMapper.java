package com.jlg.orchestration.mapper.shipping;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import com.jlg.orchestration.dto.outbound.shippingInfo.ShippingInfoResponse;

/**
 * MapStruct mapper that converts the OLE API shipping-info response into the
 * client-facing response format, adapting field names and list structures as required.
 */
@Mapper
public interface ShippingInfoResponseMapper {

	/**
	 * Maps a full OLE shipping-info response to the client response.
	 *
	 * @param response OLE response received from the downstream service
	 * @return client-facing shipping-info response
	 */
	com.jlg.orchestration.dto.inbound.shippingInfo.ShippingInfoResponse toClientResponse(ShippingInfoResponse response);

	/**
	 * Maps an OLE freight-type entry to the client format.
	 * OLE's {@code freightTerms} list is renamed to {@code freightBillingMethods};
	 * the scalar {@code freightTerm} is renamed to {@code freightBillingMethod}
	 *
	 * @param freightType OLE freight-type entry
	 * @return client-facing freight type
	 */
	@Mapping(source = "freightTerms", target = "freightBillingMethods")
	@Mapping(source = "freightTerm", target = "freightBillingMethod")
	@Mapping(source = "incoTerms", target = "incoterms")
	@Mapping(source = "incoTermRequired", target = "incotermRequired")
	com.jlg.orchestration.dto.inbound.shippingInfo.ShippingInfoResponse.FreightType toClientFreightType(
			ShippingInfoResponse.FreightType freightType);

	/**
	 * Maps an OLE freight-type item detail to the client format; {@code qtyOrdered} becomes {@code quantity}.
	 *
	 * @param itemDetail OLE item detail
	 * @return client-facing item detail
	 */
	@Mapping(source = "qtyOrdered", target = "quantity")
	com.jlg.orchestration.dto.inbound.shippingInfo.ShippingInfoResponse.ItemDetail toClientItemDetail(
			ShippingInfoResponse.ItemDetail itemDetail);

	/**
	 * Maps an OLE freight term (code/description pair) to a client freight-billing-method.
	 *
	 * @param freightTerm OLE freight term
	 * @return client freight-billing-method
	 */
	com.jlg.orchestration.dto.inbound.shippingInfo.ShippingInfoResponse.FreightBillingMethod toClientFreightBillingMethod(
			ShippingInfoResponse.FreightTerm freightTerm);

	/**
	 * Maps an OLE inco-term (code/description pair) to a client incoterm.
	 *
	 * @param incoTerm OLE inco-term
	 * @return client incoterm
	 */
	com.jlg.orchestration.dto.inbound.shippingInfo.ShippingInfoResponse.Incoterm toClientIncoterm(
			ShippingInfoResponse.IncoTerm incoTerm);

	/**
	 * Maps an OLE shipping option to the client shipping-option format.
	 *
	 * @param shippingOption OLE shipping option
	 * @return client-facing shipping option
	 */
	com.jlg.orchestration.dto.inbound.shippingInfo.ShippingInfoResponse.ShippingOption toClientShippingOption(
			ShippingInfoResponse.ShippingOption shippingOption);
}
