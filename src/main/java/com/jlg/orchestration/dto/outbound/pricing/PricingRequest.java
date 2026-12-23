package com.jlg.orchestration.dto.outbound.pricing;

import java.util.List;

public record PricingRequest(String customerNumber,
                             String salesType,
                             List<ItemDetails> itemDetails) {
    public record ItemDetails(
            String itemNumber,
            int quantity
    ){}
}
