package com.jlg.orchestration.dto.outbound.addresses;

/**
 * OLE API request payload for the addressesPagination endpoint.
 * Field names match the OLE service contract. Constructed from the client
 * request via {@link com.jlg.orchestration.mapper.addresses.AddressSearchRequestMapper}.
 */
public record AddressSearchRequest(
	int pageIndex,
	int page,
	String searchTerm,
	String sortBy,
	String sortDir,
	String customerNumber) {
}
