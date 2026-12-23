package com.jlg.orchestration.dto.inbound.orderSubmit;

import java.math.BigDecimal;
import java.util.List;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

/**
 * Client request payload for {@code POST /api/v1/orders/order-submit}.
 * Field names differ from the OLE order submit contract; the mapping (and {@code customerNumber},
 * supplied by the inbound {@code X-Customer-Number} header) is handled by
 * {@link com.jlg.orchestration.mapper.orderSubmit.OrderSubmitRequestMapper}.
 * Required fields follow the published order submit documentation.
 */
@JsonIgnoreProperties({"thirdPartyBillingSystem"})
public record OrderSubmitRequest(
		String email,
		@NotBlank String salesType,
		@NotBlank String orderDate,
		String refNumber,
		String storeId,
		@NotBlank String user,
		@NotBlank String shipWarehouse,
		@NotBlank String shipToNumber,
		@NotBlank String poNumber,
		@NotBlank String shippingInstruction,
		String primaryFreightBillingMethod,
		String primaryShipViaCode,
		String primaryShipViaCollectAccount,
		String primaryIncoterm,
		String primaryNamedPlace,
		String primaryBrokerCode,
		String primaryDeliveryMethod,
		String secondaryFreightBillingMethod,
		String secondaryShipViaCode,
		String secondaryShipViaCollectAccount,
		String secondaryIncoterm,
		String secondaryNamedPlace,
		String secondaryBrokerCode,
		String secondaryDeliveryMethod,
		String contactName,
		String contactNumber,
		String orderComments,
		@Valid FreightQuote freightQuote,
		@Valid @NotEmpty List<ItemDetail> itemDetails) {

	public record FreightQuote(
			BigDecimal freightTaxAmount,
			BigDecimal totalQuotedFreightAmount,
			Boolean freightQuotedOrder) {}

	/**
	 * Order line. {@code itemNumber} and {@code warehouseId} are strings so values such as
	 * {@code "0060023"} keep their leading zeros; unquoted JSON numbers are also accepted.
	 * {@code equipmentSerialNumber} is no longer part of the contract; it is silently ignored when
	 * sent by legacy clients (e.g. SmartEquip) and is never forwarded to OLE.
	 * {@code campaignSerialNumbers} is optional and is passed through to OLE unchanged.
	 * {@code userActions} is optional; when present, each {@code consentStatus} must be
	 * {@code accepted} or {@code declined}
	 */
	@JsonIgnoreProperties({"equipmentSerialNumber"})
	public record ItemDetail(
			@NotNull Integer sequenceNumber,
			@NotBlank String itemNumber,
			@NotNull Integer quantity,
			@NotBlank String warehouseId,
			BigDecimal taxAmount,
			BigDecimal taxRate,
			@NotNull BigDecimal unitPrice,
			@NotNull BigDecimal listPrice,
			@NotNull BigDecimal totalPrice,
			BigDecimal coreReturnAmount,
			BigDecimal coreReturnTax,
			List<String> campaignSerialNumbers,
			@Valid List<UserAction> userActions) {}

	/** Consent captured from the user for an order line. Both fields are optional. */
	public record UserAction(
			String consentType,
			@Schema(allowableValues = {"accepted", "declined"})
			@Pattern(regexp = "(?i)accepted|declined", message = "must be one of accepted, declined")
			String consentStatus) {}
}

