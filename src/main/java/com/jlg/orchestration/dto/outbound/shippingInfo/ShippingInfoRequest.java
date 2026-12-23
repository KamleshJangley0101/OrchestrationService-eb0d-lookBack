package com.jlg.orchestration.dto.outbound.shippingInfo;

import com.jlg.orchestration.mapper.shipping.ShippingInfoRequestMapper;

import java.util.List;

/**
 * OLE API request payload for the shipping-info endpoint.
 * Field names match the OLE service contract. Constructed from the client
 * request via {@link ShippingInfoRequestMapper}.
 */
public record ShippingInfoRequest(
	double cartTotal,
	String customerNumber,
	String freightTerm1,
	String freightTerm2,
	String primaryWarehouse,
	String salesType,
	String shipToNumber,
	String shippingInstruction,
	String shipviaCode1,
	String shipviaCode2,
	List<ItemDetail> itemDetails) {

	public record ItemDetail(
		String comment,
		String itemNumber,
		double listPrice,
		String netItem,
		int qtyAvailable,
		int qtyOrdered,
		double unitPrice) {
	}
}
