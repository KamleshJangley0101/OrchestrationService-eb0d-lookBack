package com.jlg.orchestration.dto.outbound.orderSubmit;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/**
 * OLE API response from the order submit endpoint.
 * Unknown fields are ignored so additive OLE changes do not break deserialization.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record OrderSubmitResponse(
	String orderStatus,
	String comOrderNumber,
	String orderNumber,
	String errorDescription) {
}
