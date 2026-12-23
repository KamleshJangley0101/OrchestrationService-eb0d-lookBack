package com.jlg.orchestration.dto.outbound.shippingInfo;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * OLE API response from the shipping-info endpoint.
 * Unknown fields received from the downstream service are silently ignored
 * via {@link JsonIgnoreProperties}.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record ShippingInfoResponse(
	boolean freeFreightEligible,
	List<SalesType> salesTypes,
	List<ShippingInstruction> shippingInstructions,
	List<FreightType> freightTypes) {

	@JsonIgnoreProperties(ignoreUnknown = true)
	public record SalesType(String code, String description) {}

	@JsonIgnoreProperties(ignoreUnknown = true)
	public record ShippingInstruction(String code, String description) {}

	@JsonIgnoreProperties(ignoreUnknown = true)
	public record FreightType(
		boolean collectAccountRequired,
		boolean brokerRequired,
		String freightShippingMethod,
		String freightTerm,
		String freightType,
		boolean incoTermRequired,
		boolean freightQuotePercentage,
		double freightQuoteAmount,
		List<ItemDetail> itemDetails,
		List<Broker> brokers,
		List<FreightTerm> freightTerms,
		List<IncoTerm> incoTerms,
		List<ShippingOption> shippingOptions) {}

	@JsonIgnoreProperties(ignoreUnknown = true)
	public record ItemDetail(
		String itemNumber,
		int qtyAvailable,
		int qtyOrdered) {}

	@JsonIgnoreProperties(ignoreUnknown = true)
	public record Broker(
		String address1,
		String address2,
		String address3,
		String brokerCode,
		String city,
		String country,
		String name,
		String state,
		String zipCode) {}

	@JsonIgnoreProperties(ignoreUnknown = true)
	public record FreightTerm(String code, String description) {}

	@JsonIgnoreProperties(ignoreUnknown = true)
	public record IncoTerm(String code, String description) {}

	@JsonIgnoreProperties(ignoreUnknown = true)
	public record ShippingOption(
		String carrier,
		String collectAccountNumber,
		@JsonProperty("default") boolean isDefault,
		String description,
		boolean enable,
		Double freightQuoteAmount,
		boolean freightQuotedOrder,
		String serviceLevel,
		String shipViaCode) {}
}
