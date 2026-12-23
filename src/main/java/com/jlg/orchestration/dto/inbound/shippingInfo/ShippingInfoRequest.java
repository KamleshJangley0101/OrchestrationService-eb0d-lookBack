package com.jlg.orchestration.dto.inbound.shippingInfo;

import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

/**
 * Client request payload for the {@code POST /api/v1/shipping/shipping-options} endpoint.
 * Describes the cart contents and shipment preferences needed to calculate
 * available freight options for an order.
 */
public record ShippingInfoRequest(
	@NotNull Double cartTotal,
	String primaryFreightBillingMethod,
	String secondaryFreightBillingMethod,
	String primaryWarehouse,
	String salesType,
	@NotBlank String shipToNumber,
	String shippingInstruction,
	String primaryShipViaCode,
	String secondaryShipViaCode,
	@NotNull List<@Valid ItemDetail> itemDetails) {

	/** A single line item within the cart being costed for shipping. */
	public record ItemDetail(
		@NotBlank String itemNumber,
		@NotNull Integer qtyAvailable,
		@NotNull Integer quantity,
		@NotNull Double listPrice,
		@NotNull Double unitPrice) {
	}
}
