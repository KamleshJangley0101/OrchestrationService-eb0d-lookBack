package com.jlg.orchestration.dto.outbound.cartItemsAvailability;

import java.util.List;

/**
 * OLE API request payload for the itemsAvailability endpoint.
 * Constructed from the client request via
 * {@link com.jlg.orchestration.mapper.cartItemsAvailability.CartItemsAvailabilityRequestMapper}.
 */
public record CartItemsAvailabilityRequest(
	String customerNumber,
	String shipToNumber,
	List<ItemDetail> items) {

	public record ItemDetail(String itemNumber, int quantity) {}
}
