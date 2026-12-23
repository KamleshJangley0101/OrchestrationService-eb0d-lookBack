package com.jlg.orchestration.mapper.cartItemsAvailability;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import com.jlg.orchestration.dto.inbound.cartItemsAvailability.CartItemsAvailabilityRequest;

/**
 * MapStruct mapper that translates the client-facing {@link CartItemsAvailabilityRequest}
 * into the OLE API request format.
 */
@Mapper
public interface CartItemsAvailabilityRequestMapper {

	/**
	 * Maps a client items-availability request to the OLE API request format.
	 * customerNumber isn't part of the client-facing request — it's supplied
	 * separately (from the {@code X-Customer-Number} header) and mapped onto the
	 * outbound request here.
	 *
	 * @param request        client-facing request
	 * @param customerNumber value of the inbound {@code X-Customer-Number} header
	 * @return OLE-formatted request ready to send to the downstream service
	 */
	@Mapping(target = "customerNumber", source = "customerNumber")
	@Mapping(target = "items", source = "request.itemDetails")
	com.jlg.orchestration.dto.outbound.cartItemsAvailability.CartItemsAvailabilityRequest toOleRequest(
			CartItemsAvailabilityRequest request, String customerNumber);
}
