package com.jlg.orchestration.dto.inbound.shippingInfo;

import static java.util.Objects.requireNonNullElse;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * Client-facing response containing the available shipping options for an order,
 * returned by the {@code POST /api/v1/shipping/shipping-options} endpoint.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record ShippingInfoResponse(
	boolean freeFreightEligible,
	List<FreightType> freightTypes,
	List<SalesType> salesTypes,
	List<ShippingInstruction> shippingInstructions) {

	public ShippingInfoResponse {
		freightTypes = requireNonNullElse(freightTypes, List.of());
		salesTypes = requireNonNullElse(salesTypes, List.of());
		shippingInstructions = requireNonNullElse(shippingInstructions, List.of());
	}

	@JsonInclude(JsonInclude.Include.NON_NULL)
	public record FreightType(
		String freightShippingMethod,
		String freightBillingMethod,
		String freightType,
		boolean incotermRequired,
		boolean brokerRequired,
		boolean collectAccountRequired,
		boolean freightQuotePercentage,
		double freightQuoteAmount,
		List<ItemDetail> itemDetails,
		List<ShippingOption> shippingOptions,
		List<Broker> brokers,
		List<FreightBillingMethod> freightBillingMethods,
		List<Incoterm> incoterms) {

		public FreightType {
			freightShippingMethod = requireNonNullElse(freightShippingMethod, "");
			freightBillingMethod = requireNonNullElse(freightBillingMethod, "");
			freightType = requireNonNullElse(freightType, "");
			itemDetails = requireNonNullElse(itemDetails, List.of());
			shippingOptions = requireNonNullElse(shippingOptions, List.of());
		}
	}

	@JsonInclude(JsonInclude.Include.NON_NULL)
	public record ItemDetail(
		String itemNumber,
		int qtyAvailable,
		int quantity) {

		public ItemDetail {
			itemNumber = requireNonNullElse(itemNumber, "");
		}
	}

	@JsonInclude(JsonInclude.Include.NON_NULL)
	public record ShippingOption(
		String carrier,
		String description,
		Double freightQuoteAmount,
		boolean freightQuotedOrder,
		String serviceLevel,
		String shipViaCode,
		String collectAccountNumber,
		boolean enable,
		@JsonProperty("default") boolean isDefault) {

		public ShippingOption {
			description = requireNonNullElse(description, "");
			shipViaCode = requireNonNullElse(shipViaCode, "");
		}
	}

	@JsonInclude(JsonInclude.Include.NON_NULL)
	public record Broker(
		String name,
		String brokerCode,
		String address1,
		String address2,
		String address3,
		String city,
		String state,
		String country,
		String zipCode) {}

	@JsonInclude(JsonInclude.Include.NON_NULL)
	public record FreightBillingMethod(String code, String description) {}

	@JsonInclude(JsonInclude.Include.NON_NULL)
	public record Incoterm(String code, String description) {}

	@JsonInclude(JsonInclude.Include.NON_NULL)
	public record SalesType(String code, String description) {

		public SalesType {
			code = requireNonNullElse(code, "");
			description = requireNonNullElse(description, "");
		}
	}

	@JsonInclude(JsonInclude.Include.NON_NULL)
	public record ShippingInstruction(String code, String description) {

		public ShippingInstruction {
			code = requireNonNullElse(code, "");
			description = requireNonNullElse(description, "");
		}
	}
}
