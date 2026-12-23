package com.jlg.orchestration.dto.inbound.tax;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.math.BigDecimal;
import java.util.List;

import com.fasterxml.jackson.annotation.JsonProperty;

public record TaxRequest(
        @NotBlank String shipToNumber, @NotEmpty @Valid List<@NotNull Item> itemDetails, @Valid FreightQuote freightQuote)
{
    public record Item(
            @NotBlank String itemNumber,
            @JsonProperty("sequenceNumber")
            @NotNull @Positive Integer sequenceNumber,
            @JsonProperty("quantity")
            @NotNull @Positive Integer quantity,
            @NotNull @DecimalMin("0.0") BigDecimal totalPrice){}

    public record FreightQuote(
            @NotNull @DecimalMin("0.0") BigDecimal totalQuotedFreightAmount){}

}
