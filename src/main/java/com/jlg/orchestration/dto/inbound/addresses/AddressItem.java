package com.jlg.orchestration.dto.inbound.addresses;

import com.fasterxml.jackson.annotation.JsonInclude;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * Client-facing representation of a single address returned by
 * {@code POST /v1/addresses/search}.
 * Optional fields with no value are left out of the JSON; required strings are
 * never null (the mapper defaults them to {@code ""}).
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record AddressItem(
	@Schema(requiredMode = Schema.RequiredMode.REQUIRED) String shipToNumber,
	@Schema(requiredMode = Schema.RequiredMode.REQUIRED) String companyName,
	@Schema(requiredMode = Schema.RequiredMode.REQUIRED) String address1,
	String address2,
	String address3,
	@Schema(requiredMode = Schema.RequiredMode.REQUIRED) String state,
	@Schema(requiredMode = Schema.RequiredMode.REQUIRED) String city,
	@Schema(requiredMode = Schema.RequiredMode.REQUIRED) String country,
	@Schema(requiredMode = Schema.RequiredMode.REQUIRED) String zipCode,
	String phoneNumber,
	String contactName) {
}
