package com.jlg.orchestration.controller;

import com.jlg.orchestration.dto.inbound.cartItemsAvailability.CartItemsAvailabilityRequest;
import com.jlg.orchestration.dto.inbound.cartItemsAvailability.CartItemsAvailabilityResponse;
import com.jlg.orchestration.dto.inbound.error.ErrorResponse;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;

@Tag(name = "Cart", description = "Cart-related endpoints for checking item availability")
public interface CartApi {

	@Operation(
		summary = "Get item availability",
		description = "Returns availability, lead time, and warehouse breakdown for the requested cart items.",
		requestBody = @io.swagger.v3.oas.annotations.parameters.RequestBody(
			required = true,
			content = @Content(
				mediaType = "application/json",
				schema = @Schema(implementation = CartItemsAvailabilityRequest.class),
				examples = @ExampleObject(
					name = "single-item",
					summary = "Availability check",
					value = """
						{
						  "shipToNumber": "00000001",
						  "itemDetails": [
						    {
						      "itemNumber": "0060023",
						      "quantity": 19
						    }
						  ]
						}"""
				)
			)
		)
	)
	@ApiResponse(responseCode = "200", description = "Item availability returned successfully",
		content = @Content(
			schema = @Schema(implementation = CartItemsAvailabilityResponse.class),
			examples = @ExampleObject(
				name = "single-item-availability",
				summary = "Availability for a single item; only shippable warehouses with stock are listed",
				value = """
					{
					  "itemDetails": [
					    {
					      "itemNumber": "0060023",
					      "primaryWarehouse": "222",
					      "leadTime": "47.0",
					      "totalAvailability": 17,
					      "splitWarehouse": true,
					      "splitWhsMessage": "Part or all of this line item quantity will ship from a Secondary Warehouse.",
					      "estimatedShipDate": "20261221",
					      "backOrderable": true,
					      "backOrderMessage": "All or part of this line item is on backorder. Estimated shipment date to fulfill entire quantity is",
					      "backOrderMessageExtention": "Partial quantities may ship sooner.",
					      "directShipItem": false,
					      "warehouseInfo": [
					        {
					          "shippable": true,
					          "qtyPerWarehouse": 17,
					          "estimatedShipDate": "20261221",
					          "warehouseId": "222",
					          "warehouseName": "JLG INDUSTRIES, INC., CLINTON, PA, 15026",
					          "city": "CLINTON",
					          "state": "PA"
					        }
					      ]
					    }
					  ]
					}"""
			)
		)
	)
	@ApiResponse(responseCode = "400", description = "Validation failed, body is malformed, or required X-Customer-Number header is missing",
                content = @Content(schema = @Schema(implementation = ErrorResponse.class),
                        examples = { @ExampleObject(name = "missing-ship-to", summary = "shipToNumber missing", value = """
				{
				  "title": "Bad Request",
				  "status": 400,
				  "errorMessage": "The request contains 1 invalid field.",
				  "errorDetails": [
				    { "field": "shipToNumber", "message": "must not be blank" }
				  ]
				}"""),
                        @ExampleObject(name = "missing-header", summary = "X-Customer-Number header missing", value = """
				{
				  "title": "Bad Request",
				  "status": 400,
				  "errorMessage": "Required header 'X-Customer-Number' is missing"
				}""") }))
	@ApiResponse(responseCode = "502", description = "Downstream OLE service is unavailable",
		content = @Content(schema = @Schema(implementation = ErrorResponse.class),
			examples = @ExampleObject(name = "ole-unreachable", summary = "OLE service did not respond", value = """
				{
				  "title": "Bad Gateway",
				  "status": 502,
				  "errorMessage": "External service invocation failed"
				}""")))
	CartItemsAvailabilityResponse getItemsAvailability(CartItemsAvailabilityRequest request, String customerNumber);
}
