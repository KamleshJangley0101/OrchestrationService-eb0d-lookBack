package com.jlg.orchestration.dto.inbound.tax;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.math.BigDecimal;
import java.util.List;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record TaxResponse(List<Item> itemDetails, FreightQuote freightQuote){

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record Item(
            @JsonIgnore String itemNumber,
            @JsonProperty("sequenceNumber") Integer lineSequenceNumber,
            BigDecimal taxAmount,
            @JsonProperty("taxRate") BigDecimal rate,
            @JsonProperty("coreReturnTaxAmount") BigDecimal coreReturnTax){}

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record FreightQuote(
            BigDecimal freightTaxAmount){}
}
