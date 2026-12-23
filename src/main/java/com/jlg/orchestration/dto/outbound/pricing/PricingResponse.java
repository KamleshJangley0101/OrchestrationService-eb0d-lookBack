package com.jlg.orchestration.dto.outbound.pricing;

import java.math.BigDecimal;
import java.util.List;

public record PricingResponse(
        List<ItemDetail> itemDetails
) {
    public record ItemDetail(
            BigDecimal unitPrice,
            String itemNumber,
            BigDecimal totalPrice,
            BigDecimal salePrice,
            boolean netItem,
            BigDecimal listPrice
    ){}
}
