package com.jlg.orchestration.dto.outbound.tax;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.math.BigDecimal;
import java.util.List;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record TaxRequest(
    String customerNumber,
    String shipToNumber,
    List<Item> listItems, FreightQuote freightQuote)

{
    public record Item(
            String itemNumber,
            Integer lineSequenceNumber,
            Integer orderQuantity,
            BigDecimal totalPrice){}

    public record FreightQuote(
            BigDecimal totalQuotedFreightAmount){}

}
