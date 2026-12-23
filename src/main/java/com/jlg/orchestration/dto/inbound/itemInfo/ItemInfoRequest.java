package com.jlg.orchestration.dto.inbound.itemInfo;
import java.util.List;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
/**
 * Client request payload for {@code POST /api/v1/products/item-info}.
 * The request mapper maps itemDetails to downstream items
 * and adds customerNumber from the X-Customer-Number header.
 */
public record ItemInfoRequest(@NotEmpty @Valid List<Item> itemDetails) {
        public record Item(@NotBlank String itemNumber) {}
}