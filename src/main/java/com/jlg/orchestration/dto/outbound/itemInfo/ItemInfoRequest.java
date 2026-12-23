package com.jlg.orchestration.dto.outbound.itemInfo;
import java.util.List;
/**
 * OLE itemInfo request ({@code /api/v1/products/itemInfo}). Same shape as the client
 * request plus {@code customerNumber}, taken from the inbound {@code X-Customer-Number} header.
 */
public record ItemInfoRequest(
        /** Sourced from the inbound {@code X-Customer-Number} header. */
        String customerNumber,
        List<Item> items) {
        public record Item(String itemNumber) {}
}