package com.jlg.orchestration.dto.outbound.orderSubmit;
import java.util.List;
import com.fasterxml.jackson.annotation.JsonProperty;
/**
 * OLE order submit request ({@code /api/v1/orders/orderSubmit}). Same shape as the client
 * request plus {@code customerNumber}, taken from the inbound {@code X-Customer-Number} header.
 */
public record OrderSubmitRequest(
        /** Sourced from the inbound {@code X-Customer-Number} header. */
        String customerNumber,
        String email,
        String purchaseType,
        String salesType,
        String orderDate,
        String refNumber,
        String storeId,
        String user,
        String shipWarehouse,
        String shipToNumber,
        String poNumber,
        String shippingInstruction,
        // primary shipping
        String freight,
        String shipViaCode,
        String shipViaAccount,
        String incoTerm,
        String namedPlace1,
        String broker,
        String deliveryMethod,
        // secondary shipping
        String freight2,
        String shipVia2,
        String shipViaCC2,
        String incoTerm2,
        String namedPlace2,
        String broker2,
        String deliveryMethod2,
        FreightQuote freightQuote,
        String contactName,
        String contactNumber,
        String orderComments,
        List<OrderDetail> orderDetails,
        List<SpecialCharge> specialCharges) {
        // OLE requires every scalar as a JSON string, e.g. "true", "846.65", "1".
        public record FreightQuote(
                String freightTaxAmount,
                String totalQuotedFreightAmount,
                String freightQuotedOrder) {}
        public record OrderDetail(
                String lineSequenceNumber,
                String itemNumber,
                String orderQuantity,
                String warehouse,
                String taxAmount,
                String taxRate,
                String unitPrice,
                String listPrice,
                String totalPrice,
                String coreReturnAmount,
                @JsonProperty("coreReturnTaxAmount") 
                String coreReturnTax,
                List<String> campaignSerialNumbers,
                List<UserAction> userActions) {}        
        public record UserAction(
                String consentType,
                String consentStatus) {}
        /** Non-item charge such as a coupon; {@code amount} may be negative. */
        public record SpecialCharge(
                String sequence,
                String chargeId,
                String chargeCode,
                String amount,
                String itemReference,
                String description) {}
}