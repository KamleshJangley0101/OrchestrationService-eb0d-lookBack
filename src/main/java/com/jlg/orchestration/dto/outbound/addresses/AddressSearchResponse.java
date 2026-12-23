package com.jlg.orchestration.dto.outbound.addresses;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/**
 * OLE API response from the addressesPagination endpoint.
 * Unknown fields received from the downstream service are silently ignored.
 * via {@link JsonIgnoreProperties}.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record AddressSearchResponse(
	boolean collectionPaged,
	int count,
	int endingIndex,
	int limit,
	int offset,
	int startingIndex,
	int totalNumberOfItems,
	int totalResults,
	boolean totalResultsParam,
	List<AddressItem> items) {
}
