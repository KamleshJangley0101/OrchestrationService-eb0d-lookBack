package com.jlg.orchestration.mapper.addresses;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import com.jlg.orchestration.dto.outbound.addresses.AddressSearchResponse;

/**
 * MapStruct mapper that converts the OLE API addressesPagination response into the
 * client-facing response format.
 */
@Mapper
public interface AddressSearchResponseMapper {

	/**
	 * Maps a full OLE address-search response to the client response.
	 * OLE's {@code collectionPaged} becomes {@code hasMore}.
	 * A missing {@code items} list is returned as an empty list.
	 *
	 * @param response OLE response received from the downstream service
	 * @return client-facing address-search response
	 */
	@Mapping(target = "hasMore", source = "collectionPaged")
	@Mapping(target = "items", source = "items", defaultExpression = "java(java.util.List.of())")
	com.jlg.orchestration.dto.inbound.addresses.AddressSearchResponse toClientResponse(AddressSearchResponse response);

	/**
	 * Maps an OLE address item to the client-facing address item.
	 * OLE's {@code postalCode} becomes {@code zipCode}. Required strings OLE doesn't send
	 * are returned as {@code ""}; optional ones stay {@code null} and are omitted from the JSON.
	 *
	 * @param item OLE address item
	 * @return client-facing address item
	 */
	@Mapping(target = "zipCode", source = "postalCode", defaultValue = "")
	@Mapping(target = "shipToNumber", source = "shipToNumber", defaultValue = "")
	@Mapping(target = "companyName", source = "companyName", defaultValue = "")
	@Mapping(target = "address1", source = "address1", defaultValue = "")
	@Mapping(target = "state", source = "state", defaultValue = "")
	@Mapping(target = "city", source = "city", defaultValue = "")
	@Mapping(target = "country", source = "country", defaultValue = "")
	com.jlg.orchestration.dto.inbound.addresses.AddressItem toClientAddressItem(
			com.jlg.orchestration.dto.outbound.addresses.AddressItem item);
}
