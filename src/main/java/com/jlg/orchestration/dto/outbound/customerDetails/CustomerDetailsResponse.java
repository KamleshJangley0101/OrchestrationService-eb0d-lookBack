package com.jlg.orchestration.dto.outbound.customerDetails;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/**
 * Customer details response received from ATG.
 */

@JsonIgnoreProperties(ignoreUnknown = true)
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
