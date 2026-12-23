package com.jlg.orchestration.dto.inbound.cartItemsAvailability;

import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

/**
 * Client request payload for the {@code POST /api/v1/cart/items-availability} endpoint.
 */
public record CartItemsAvailabilityRequest(
	@NotBlank String shipToNumber,
	@NotNull @Valid List<ItemDetail> itemDetails) {

	public record ItemDetail(
		@NotBlank String itemNumber,
		@Positive int quantity) {}
}
