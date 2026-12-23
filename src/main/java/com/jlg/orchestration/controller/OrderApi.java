package com.jlg.orchestration.controller;

import com.jlg.orchestration.dto.inbound.error.ErrorResponse;
import com.jlg.orchestration.dto.inbound.orderDetail.OrderDetailResponse;
import com.jlg.orchestration.dto.inbound.orderSubmit.OrderSubmitRequest;
import com.jlg.orchestration.dto.inbound.orderSubmit.OrderSubmitResponse;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.enums.ParameterIn;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;

@Tag(name = "Orders", description = "Order-related endpoints for placing and retrieving orders")
public interface OrderApi {

	@Operation(
		summary = "Submit an order",
		description = "Submits a validated order to the OLE back end and returns the resulting order confirmation.",
		requestBody = @io.swagger.v3.oas.annotations.parameters.RequestBody(
			required = true,
			content = @Content(
				mediaType = "application/json",
				schema = @Schema(implementation = OrderSubmitRequest.class),
				examples = @ExampleObject(
					name = "parts-order",
					summary = "Single-line parts order with a freight quote",
					value = """
{
  "email": "aswad@supreme-techsolutions.com",
  "salesType": "S11",
  "orderDate": "20260928",
  "refNumber": "556343",
  "storeId": "2342",
  "user": "aswad@supreme-techsolutions.com",
  "shipWarehouse": "401",
  "shipToNumber": "00014097",
  "poNumber": "TEST",
  "shippingInstruction": "PARTIAL & B/O",
  "orderComments": "Deliver to dock 3",
  "primaryFreightBillingMethod": "C",
  "primaryShipViaCode": "01",
  "primaryShipViaCollectAccount": "HFLAS",
  "primaryIncoterm": "01",
  "primaryNamedPlace": "01",
  "primaryBrokerCode": "01",
  "primaryDeliveryMethod": "GROUND",
  "secondaryFreightBillingMethod": "P",
  "secondaryShipViaCode": "28",
  "secondaryShipViaCollectAccount": "HDKAH",
  "secondaryIncoterm": "01",
  "secondaryNamedPlace": "01",
  "secondaryBrokerCode": "01",
  "secondaryDeliveryMethod": "BEST WAY*",
  "contactName": "Shaik",
  "contactNumber": "34623463",
  "freightQuote": {
    "freightTaxAmount": 2.23,
    "totalQuotedFreightAmount": 13.43,
    "freightQuotedOrder": true
  },
  "itemDetails": [
    {
      "sequenceNumber": 1,
      "itemNumber": "0060023",
      "quantity": 1,
      "warehouseId": "222",
      "taxAmount": 12.0,
      "taxRate": 0.003,
      "unitPrice": 846.65,
      "listPrice": 1343.89,
      "totalPrice": 846.65,
      "coreReturnAmount": 50.00,
      "coreReturnTax": 4.13,
      "campaignSerialNumbers": ["CMP-0001", "CMP-0002"],
      "userActions": [
        { "consentType": "CAMPAIGN", "consentStatus": "accepted" }
      ]
    }
  ]
}"""
				)
			)
		)
	)
	@ApiResponse(responseCode = "201", description = "Order submitted successfully",
		content = @Content(
			schema = @Schema(implementation = OrderSubmitResponse.class),
			examples = @ExampleObject(
				name = "order-accepted",
				summary = "Order accepted by OLE",
				value = """
					{
					  "comOrderNumber": "COM-100045",
					  "orderId": "JLG-70001234"
					}"""
			)
		)
	)
	@ApiResponse(responseCode = "400", description = "Required X-Customer-Number header is missing",
		content = @Content(schema = @Schema(implementation = ErrorResponse.class),
			examples = @ExampleObject(name = "missing-header", summary = "X-Customer-Number header missing", value = """
				{
				  "title": "Bad Request",
				  "status": 400,
				  "errorMessage": "Required header 'X-Customer-Number' is missing"
				}""")))
	@ApiResponse(responseCode = "502", description = "Downstream OLE service is unavailable",
		content = @Content(schema = @Schema(implementation = ErrorResponse.class),
			examples = @ExampleObject(name = "ole-unreachable", summary = "OLE service did not respond", value = """
				{
				  "title": "Bad Gateway",
				  "status": 502,
				  "errorMessage": "External service invocation failed"
				}""")))
	OrderSubmitResponse submitOrder(OrderSubmitRequest request, String customerNumber);

	@Operation(
		summary = "Get order detail",
		description = "Retrieves a single order, including its line items, "
			+ "shipments and shipping address, from the OLE back end.",
		parameters = {
			@Parameter(in = ParameterIn.PATH, name = "orderId", required = true,
				description = "OLE order number", example = "e22619760"),
			@Parameter(in = ParameterIn.HEADER, name = "X-Customer-Number", required = true,
				description = "Customer number the order belongs to", example = "1001001")
		}
	)
	@ApiResponse(responseCode = "200", description = "Order detail retrieved successfully",
		content = @Content(
			schema = @Schema(implementation = OrderDetailResponse.class),
			examples = @ExampleObject(
				name = "order-detail",
				summary = "Single-line parts order",
				value = """
					{
					  "salesType": "S11",
					  "salesTypeText": "CONVENTIONAL ORDER",
					  "orderDate": "2026-09-28T00:00:00-05:00",
					  "orderId": "e22619760",
					  "storeId": "2342",
					  "user": "aswad@supreme-techsolutions.com",
					  "sellWarehouse": "",
					  "shipWarehouse": "401",
					  "shipToNumber": "00014097",
					  "poNumber": "TEST",
					  "shippingInstruction": "PARTIAL & B/O",
					  "orderComments": "Deliver to dock 3",
					  "primaryFreightBillingMethod": "P",
					  "primaryShipViaCode": "01",
					  "primaryDeliveryMethod": "GROUND",
					  "secondaryFreightBillingMethod": "P",
					  "secondaryShipViaCode": "28",
					  "secondaryDeliveryMethod": "BEST WAY*",
					  "totalQuotedFreightAmount": 0.0,
					  "freightQuotedOrder": false,
					  "itemDetails": [
					    {
					      "sequenceNumber": 1,
					      "itemNumber": "0060023",
					      "itemDescription": "ACTUATOR, ADECO",
					      "quantity": 1,
					      "warehouse": "222",
					      "taxAmount": 0.0,
					      "taxRate": 0.0,
					      "unitPrice": 846.65,
					      "listPrice": 0.0,
					      "totalPrice": 846.65,
					      "freightBillingMethod": "P",
					      "shipViaCode": "01",
					      "deliveryMethod": "GROUND"
					    }
					  ],
					  "shipments": [],
					  "shippingAddress": {
					    "address1": "2410 FM 523",
					    "city": "OYSTER CREEK",
					    "state": "TX",
					    "country": "US",
					    "zipCode": "77541"
					  }
					}"""
			)
		)
	)
	@ApiResponse(responseCode = "400", description = "Required X-Customer-Number header is missing",
		content = @Content(schema = @Schema(implementation = ErrorResponse.class),
			examples = @ExampleObject(name = "missing-header", summary = "X-Customer-Number header missing", value = """
				{
				  "title": "Bad Request",
				  "status": 400,
				  "errorMessage": "Required header 'X-Customer-Number' is missing"
				}""")))
	@ApiResponse(responseCode = "404", description = "Order not found in OLE",
		content = @Content(schema = @Schema(implementation = ErrorResponse.class),
			examples = @ExampleObject(name = "order-not-found", summary = "OLE has no order with this ID", value = """
				{
				  "title": "Not Found",
				  "status": 404,
				  "errorMessage": "Order not found"
				}""")))
	@ApiResponse(responseCode = "502", description = "Downstream OLE service is unavailable",
		content = @Content(schema = @Schema(implementation = ErrorResponse.class),
			examples = @ExampleObject(name = "ole-unreachable", summary = "OLE service did not respond", value = """
				{
				  "title": "Bad Gateway",
				  "status": 502,
				  "errorMessage": "External service invocation failed"
				}""")))
	OrderDetailResponse getOrderDetail(String orderId, String customerNumber);
}
