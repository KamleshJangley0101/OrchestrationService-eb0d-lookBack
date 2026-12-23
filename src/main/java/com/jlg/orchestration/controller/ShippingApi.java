package com.jlg.orchestration.controller;
import com.jlg.orchestration.dto.inbound.error.ErrorResponse;
import com.jlg.orchestration.dto.inbound.shippingInfo.ShippingInfoRequest;
import com.jlg.orchestration.dto.inbound.shippingInfo.ShippingInfoResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
@Tag(name = "Shipping", description = "Shipping-related endpoints for calculating shipping options")
public interface ShippingApi {
	@Operation(
		summary = "Get shipping information",
		description = "Returns available freight types, shipping options, and free-freight eligibility for the given cart and ship-to address.",
		requestBody = @io.swagger.v3.oas.annotations.parameters.RequestBody(
			required = true,
			content = @Content(
				mediaType = "application/json",
				schema = @Schema(implementation = ShippingInfoRequest.class),
				examples = @ExampleObject(
					name = "typical-order",
					summary = "Single line item, parcel and truck freight billing methods",
					value = """
						{
						  "cartTotal": 150.00,
						  "primaryFreightBillingMethod": "P",
						  "secondaryFreightBillingMethod": "C",
						  "primaryWarehouse": "MCC",
						  "salesType": "S10",
						  "shipToNumber": "00000001",
						  "shippingInstruction": "PARTIAL & B/O",
						  "primaryShipViaCode": "711",
						  "secondaryShipViaCode": "28",
						  "itemDetails": [
						    { "itemNumber": "1001091125", "qtyAvailable": 10, "quantity": 2, "listPrice": 75.00, "unitPrice": 75.00 }
						  ]
						}"""
				)
			)
		)
	)
	@ApiResponse(responseCode = "200", description = "Shipping options returned successfully",
		content = @Content(
			schema = @Schema(implementation = ShippingInfoResponse.class),
			examples = @ExampleObject(
				name = "parcel-dhl",
				summary = "Primary parcel freight with a single DHL option",
				value = """
					{
					  "freeFreightEligible": false,
					  "freightTypes": [{
					    "freightShippingMethod": "Parcel",
					    "freightBillingMethod": "P",
					    "freightType": "Primary",
					    "incotermRequired": true,
					    "brokerRequired": true,
					    "collectAccountRequired": false,
					    "freightQuotePercentage": false,
					    "freightQuoteAmount": 0.0,
					    "itemDetails": [
					      { "itemNumber": "1001091125", "qtyAvailable": 1, "quantity": 1 }
					    ],
					    "shippingOptions": [{
					      "carrier": "DHL",
					      "description": "DHL(WW PRIORITY)INTL/CAN ONLY",
					      "freightQuoteAmount": 0.0,
					      "freightQuotedOrder": false,
					      "serviceLevel": "EXPRESS WORLDWIDE",
					      "shipViaCode": "711",
					      "enable": true,
					      "default": true
					    }],
					    "brokers": [{
					      "name": "ICE CORP - MISSISSAUGA - ON",
					      "brokerCode": "101",
					      "address1": "1600 COURTNEYPARK DR E",
					      "city": "MISSISSAUGA",
					      "state": "ON",
					      "country": "CA",
					      "zipCode": "L5T2W8"
					    }],
					    "freightBillingMethods": [
					      { "code": "P", "description": "Prepaid Freight" },
					      { "code": "C", "description": "Collect Freight" }
					    ],
					    "incoterms": [
					      { "code": "CPT", "description": "Carriage Paid To (CPT)" },
					      { "code": "DAP", "description": "Delivered at Place (DAP)" }
					    ]
					  }],
					  "salesTypes": [{ "code": "S10", "description": "Priority Order" }],
					  "shippingInstructions": [{ "code": "COMPLETE", "description": "COMPLETE" }]
					}"""
			)
		)
	)
	@ApiResponse(responseCode = "400", description = "Validation failed — one or more request fields are invalid",
		content = @Content(
			schema = @Schema(implementation = ErrorResponse.class),
			examples = @ExampleObject(
				name = "missing-ship-to",
				summary = "shipToNumber is required but was not provided",
				value = """
					{
					  "title": "Bad Request",
					  "status": 400,
					  "errorMessage": "The request contains 1 invalid field.",
					  "errorDetails": [
					    { "field": "shipToNumber", "message": "must not be blank" }
					  ]
					}"""
			)
		)
	)
	@ApiResponse(responseCode = "502", description = "Downstream OLE service is unavailable",
		content = @Content(
			schema = @Schema(implementation = ErrorResponse.class),
			examples = @ExampleObject(
				name = "ole-unreachable",
				summary = "OLE service did not respond",
				value = """
					{
					  "title": "Bad Gateway",
					  "status": 502,
					  "errorMessage": "External service invocation failed"
					}"""
			)
		)
	)
	ShippingInfoResponse getShippingInfo(ShippingInfoRequest request, String customerNumber);
}
