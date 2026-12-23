package com.jlg.orchestration.dto.inbound.orderSubmit;

/**
 * Client response payload for the {@code POST /api/v1/orders/submit} endpoint.
 * Mapped from the OLE response by
 * {@link com.jlg.orchestration.mapper.orderSubmit.OrderSubmitResponseMapper}.
 *
 * @param comOrderNumber   commerce order number assigned by the ordering front end
 * @param orderId          JLG order identifier assigned by the back end
 */
public record OrderSubmitResponse(
	String comOrderNumber,
	String orderId) {
}
