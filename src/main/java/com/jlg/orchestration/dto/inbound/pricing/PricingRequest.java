package com.jlg.orchestration.dto.inbound.pricing;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Positive;
import java.util.List;

public record PricingRequest(
        String salesType,
        @NotEmpty @Valid
        List<Item> itemDetails)
 {
     public record Item(
             @NotBlank String itemNumber,
             @Positive int quantity){ }

}
