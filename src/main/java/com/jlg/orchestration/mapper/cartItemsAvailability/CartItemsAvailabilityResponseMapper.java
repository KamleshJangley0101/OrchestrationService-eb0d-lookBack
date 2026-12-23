package com.jlg.orchestration.mapper.cartItemsAvailability;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import com.jlg.orchestration.dto.outbound.cartItemsAvailability.CartItemsAvailabilityResponse;

/**
 * MapStruct mapper that translates the OLE API {@link CartItemsAvailabilityResponse}
 * into the client-facing response format. OLE's {@code itemsAvailability} list is exposed to clients as {@code itemDetails}; other fields map by name.
 * Defaults for required fields OLE doesn't send are applied by the client DTO's compact constructors.
 */
@Mapper
public interface CartItemsAvailabilityResponseMapper {

	@Mapping(target = "itemDetails", source = "itemsAvailability")
	com.jlg.orchestration.dto.inbound.cartItemsAvailability.CartItemsAvailabilityResponse toClientResponse(
			CartItemsAvailabilityResponse response);

	/**
	 * Maps an OLE item entry to the client format. OLE's {@code splitWarehouse} is {@code "Y"}/{@code "N"};
	 * the client gets {@code true} for {@code "Y"} and {@code false} for anything else, including a missing value.
	 */
	@Mapping(target = "splitWarehouse", expression = "java(\"Y\".equalsIgnoreCase(itemAvailability.splitWarehouse()))")
	com.jlg.orchestration.dto.inbound.cartItemsAvailability.CartItemsAvailabilityResponse.ItemAvailability toClientItemAvailability(
			CartItemsAvailabilityResponse.ItemAvailability itemAvailability);

	/**
	 * Maps an OLE warehouse entry to the client format. OLE's {@code shippable} is {@code "Y"}/{@code "N"};
	 * the client gets {@code true} for {@code "Y"} and {@code false} for anything else, including a missing value.
	 */
	@Mapping(target = "shippable", expression = "java(\"Y\".equalsIgnoreCase(warehouseInfo.shippable()))")
	com.jlg.orchestration.dto.inbound.cartItemsAvailability.CartItemsAvailabilityResponse.WarehouseInfo toClientWarehouseInfo(
			CartItemsAvailabilityResponse.WarehouseInfo warehouseInfo);
}
