package com.jlg.orchestration.dto.inbound.customerDetails;

import com.fasterxml.jackson.annotation.JsonInclude;

/***
 * Client-facing response for Customer Details API.
 * Contains customer configuration, order defaults
 * and customer-specific setting*/

@JsonInclude(JsonInclude.Include.NON_NULL)
public record CustomerDetailsResponse(
        String customerNumber,
        String customerName,
        String customerType,
        String defaultCurrencyCode,
        Boolean allowStoreId,
        Boolean storeIdRequired,
        Boolean taxEnabled,
        Boolean preventShipToZero,
        Boolean allowChangeShipTo,
        Boolean allowOrderComments,
        Boolean showItemNet) {


}
