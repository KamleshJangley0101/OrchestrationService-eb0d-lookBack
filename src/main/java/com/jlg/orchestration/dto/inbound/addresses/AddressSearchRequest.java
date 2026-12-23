package com.jlg.orchestration.dto.inbound.addresses;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;

/**
 * Client request payload for the {@code POST /v1/addresses/search} endpoint.
 */
public record AddressSearchRequest(
	@Schema(description = "Number of results per page", defaultValue = "10", example = "10", minimum = "1")
	@Min(value = 1, message = "must be greater than or equal to 1")
	Integer limit,

	@Schema(description = "Page number to return", defaultValue = "1", example = "1", minimum = "1")
	@Min(value = 1, message = "must be greater than or equal to 1")
	Integer offset,

	String searchTerm,

	@Schema(description = "Field to sort by", defaultValue = "customerName",
		allowableValues = {"shipToNumber", "address1", "address2", "city", "state", "zipCode", "country", "customerName"})
	@Pattern(regexp = "(?i)|shipToNumber|address1|address2|city|state|zipCode|country|customerName",
		message = "must be one of shipToNumber, address1, address2, city, state, zipCode, country, customerName")
	String sortBy,

	@Schema(description = "Sort direction", defaultValue = "desc", allowableValues = {"asc", "desc"})
	@Pattern(regexp = "(?i)|asc|desc", message = "must be one of asc, desc")
	String sortDir) {
}
