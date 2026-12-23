package com.jlg.orchestration.service;

import java.util.List;

import org.mapstruct.factory.Mappers;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import com.jlg.orchestration.client.RestApiClient;
import com.jlg.orchestration.dto.inbound.cartItemsAvailability.CartItemsAvailabilityRequest;
import com.jlg.orchestration.dto.inbound.cartItemsAvailability.CartItemsAvailabilityResponse;
import com.jlg.orchestration.dto.inbound.cartItemsAvailability.CartItemsAvailabilityResponse.ItemAvailability;
import com.jlg.orchestration.dto.inbound.cartItemsAvailability.CartItemsAvailabilityResponse.WarehouseInfo;
import com.jlg.orchestration.mapper.cartItemsAvailability.CartItemsAvailabilityRequestMapper;
import com.jlg.orchestration.mapper.cartItemsAvailability.CartItemsAvailabilityResponseMapper;

/**
 * Orchestrates cart items-availability lookups by translating the client request into the
 * OLE API format, invoking the downstream service, and mapping the response back.
 */
@Service
public class CartService {

	private static final String CART_ITEMS_AVAILABILITY_API = "cart-items-availability";
	private static final CartItemsAvailabilityRequestMapper REQUEST_MAPPER =
			Mappers.getMapper(CartItemsAvailabilityRequestMapper.class);
	private static final CartItemsAvailabilityResponseMapper RESPONSE_MAPPER =
			Mappers.getMapper(CartItemsAvailabilityResponseMapper.class);

	private final RestApiClient apiClient;
	private final String oleApisBaseUrl;

	/**
	 * @param apiClient      HTTP client used to invoke downstream OLE REST endpoints
	 * @param oleApisBaseUrl base URL for all OLE API calls (bound from {@code ole-apis.base-url})
	 */
	public CartService(RestApiClient apiClient, @Value("${ole-apis.base-url}") String oleApisBaseUrl) {
		this.apiClient = apiClient;
		this.oleApisBaseUrl = oleApisBaseUrl;
	}

	/**
	 * Fetches item availability from the OLE back end for the given cart contents.
	 * Warehouses that can't fulfil the item (not shippable, or no stock) are removed from each item's
	 * {@code warehouseInfo}; see {@link #isAvailable(WarehouseInfo)}.
	 *
	 * @param request        client-facing request with the ship-to number and requested items
	 * @param customerNumber value of the inbound {@code X-Customer-Number} header, forwarded
	 *                       to OLE in the outbound request body
	 * @return availability details for each requested item; an empty list if OLE returns no body
	 * @throws com.jlg.orchestration.exception.OutboundApiException if the downstream call fails
	 */
	public CartItemsAvailabilityResponse getItemsAvailability(CartItemsAvailabilityRequest request, String customerNumber) {
		com.jlg.orchestration.dto.outbound.cartItemsAvailability.CartItemsAvailabilityResponse oleResponse =
				apiClient.post(oleApisBaseUrl, CART_ITEMS_AVAILABILITY_API,
						REQUEST_MAPPER.toOleRequest(request, customerNumber),
						com.jlg.orchestration.dto.outbound.cartItemsAvailability.CartItemsAvailabilityResponse.class);
		CartItemsAvailabilityResponse response = RESPONSE_MAPPER.toClientResponse(oleResponse);
		if (response == null) {
			return new CartItemsAvailabilityResponse(List.of());
		}
		return new CartItemsAvailabilityResponse(
				response.itemDetails().stream().map(CartService::withAvailableWarehousesOnly).toList());
	}

	private static ItemAvailability withAvailableWarehousesOnly(ItemAvailability item) {
		List<WarehouseInfo> available = item.warehouseInfo().stream()
				.filter(CartService::isAvailable)
				.toList();
		return new ItemAvailability(
				item.itemNumber(), item.primaryWarehouse(), item.leadTime(), item.totalAvailability(),
				item.splitWarehouse(), item.splitWhsMessage(), item.estimatedShipDate(), item.backOrderable(),
                item.backOrderMessage(), item.backOrderMessageExtention(),item.directShipItem(),available);

	}

	/** A warehouse is returned to the client only if it can ship the item and has stock. */
	static boolean isAvailable(WarehouseInfo warehouse) {
		return warehouse != null && warehouse.shippable() && warehouse.qtyPerWarehouse() > 0;
	}
}

