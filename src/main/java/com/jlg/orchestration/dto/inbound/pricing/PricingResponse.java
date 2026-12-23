package com.jlg.orchestration.dto.inbound.pricing;

import java.math.BigDecimal;
import java.util.List;

public record PricingResponse(
        List<Item> itemDetails
) {
    public record Item(
            String itemNumber,
            boolean netItem,
            BigDecimal listPrice,
            BigDecimal unitPrice,
            BigDecimal totalPrice
    ){}
}
