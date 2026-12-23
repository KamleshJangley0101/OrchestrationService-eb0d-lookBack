package com.jlg.orchestration.dto.outbound.tax;

import java.math.BigDecimal;
import java.util.List;

public record TaxResponse(
        List<Item> listItems, FreightQuote freightQuote)
{
    public record Item(BigDecimal rate, Integer lineSequenceNumber, BigDecimal taxAmount, BigDecimal coreReturnTax){}

    public record FreightQuote( String freightTaxAmount){}

}
