package com.jlg.orchestration.dto.inbound.addresses;

import java.util.List;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * Client-facing paginated address list returned by {@code POST /v1/addresses/search}.
 */
public record AddressSearchResponse(
	@Schema(requiredMode = Schema.RequiredMode.REQUIRED) boolean hasMore,
	@Schema(requiredMode = Schema.RequiredMode.REQUIRED) int limit,
	@Schema(requiredMode = Schema.RequiredMode.REQUIRED) int offset,
	@Schema(requiredMode = Schema.RequiredMode.REQUIRED) int startingIndex,
	@Schema(requiredMode = Schema.RequiredMode.REQUIRED) int endingIndex,
	@Schema(requiredMode = Schema.RequiredMode.REQUIRED) int totalResults,
	@Schema(requiredMode = Schema.RequiredMode.REQUIRED) List<AddressItem> items) {
}
