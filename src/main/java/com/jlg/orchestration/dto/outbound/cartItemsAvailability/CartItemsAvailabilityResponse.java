package com.jlg.orchestration.dto.outbound.cartItemsAvailability;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/**
 * OLE API response from the itemsAvailability endpoint.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record CartItemsAvailabilityResponse(
	List<ItemAvailability> itemsAvailability) {

	@JsonIgnoreProperties(ignoreUnknown = true)
	public record ItemAvailability(
		String itemNumber,
		String primaryWarehouse,
		String leadTime,
		int totalAvailability,
		String splitWarehouse,
		String splitWhsMessage,
		String estimatedShipDate,
		boolean backOrderable,
		String backOrderMessage,
		String backOrderMessageExtention,
		boolean directShipItem,
		boolean displayEstimatedShipDate,
		List<WarehouseInfo> warehouseInfo) {}

	@JsonIgnoreProperties(ignoreUnknown = true)
	public record WarehouseInfo(
		String shippable,
		int qtyPerWarehouse,
		String estimatedShipDate,
		String warehouseId,
		String warehouseName,
		String city,
		String state) {}
}
