package com.jlg.orchestration.dto.inbound.cartItemsAvailability;

import static java.util.Objects.requireNonNullElse;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonInclude;

/**
 * Client-facing response containing item availability information, returned by the
 * {@code POST /api/v1/cart/items-availability} endpoint.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record CartItemsAvailabilityResponse(
	List<ItemAvailability> itemDetails) {

	public CartItemsAvailabilityResponse {
		itemDetails = requireNonNullElse(itemDetails, List.of());
	}

	@JsonInclude(JsonInclude.Include.NON_NULL)
	public record ItemAvailability(
		String itemNumber,
		String primaryWarehouse,
		String leadTime,
		int totalAvailability,
		boolean splitWarehouse,
		String splitWhsMessage,
		String estimatedShipDate,
		boolean backOrderable,
		String backOrderMessage,
		String backOrderMessageExtention,
		boolean directShipItem,
		List<WarehouseInfo> warehouseInfo) {

		public ItemAvailability {
			itemNumber = requireNonNullElse(itemNumber, "");
			primaryWarehouse = requireNonNullElse(primaryWarehouse, "");
			warehouseInfo = requireNonNullElse(warehouseInfo, List.of());
		}
	}

	@JsonInclude(JsonInclude.Include.NON_NULL)
	public record WarehouseInfo(
		boolean shippable,
		int qtyPerWarehouse,
		String estimatedShipDate,
		String warehouseId,
		String warehouseName,
		String city,
		String state) {

		public WarehouseInfo {
			warehouseId = requireNonNullElse(warehouseId, "");
		}
	}
}
