package com.jlg.orchestration.controller;

import com.jlg.orchestration.dto.inbound.error.ErrorResponse;
import com.jlg.orchestration.dto.inbound.itemInfo.ItemInfoRequest;
import com.jlg.orchestration.dto.inbound.itemInfo.ItemInfoResponse;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;

@Tag(name = "Products", description = "Product endpoints for item information")
public interface ItemInfoApi {

        @Operation(
                summary = "Get item info",
                description = "Returns item details (description, flags, dimensions, cross references, supersession) "
                                + "from ATG. The customer number is taken from the X-Customer-Number header.",
                requestBody = @io.swagger.v3.oas.annotations.parameters.RequestBody(
                        required = true,
                        content = @Content(
                                mediaType = "application/json",
                                schema = @Schema(implementation = ItemInfoRequest.class),
                                examples = @ExampleObject(
                                        name = "single-item",
                                        summary = "Item info lookup",
                                        value = """
                                                {
                                                  "itemDetails": [ { "itemNumber": "7302010S" } ]
                                                }"""
                                )
                        )
                )
        )
        @ApiResponse(responseCode = "200", description = "Item info returned successfully",
                content = @Content(
                        schema = @Schema(implementation = ItemInfoResponse.class),
                        examples = @ExampleObject(
                                name = "single-item-info",
                                summary = "Item info for one item (abridged)",
                                value = """
                                        {
                                          "itemDetails": [
                                            {
                                              "itemNumber": "236259GT",
                                              "orderable": true,
                                              "serialized": false,
                                              "commodityCode": "360",
                                              "itemDescription": "GN-PUMP, FUEL",
                                              "displayItemNumber": "GN07.0501.0050",
                                              "itemHeight": 3.0,
                                              "alternateItemsExist": false,
                                              "unitOfMeasure": "EA",
                                              "crossRefParts": [ "GN214691", "236259GT" ],
                                              "itemWeight": 0.0,
                                              "warehouseId": "222",
                                              "messages": [ { "messageId": "W001", "messageDesc": "Item ships from alternate warehouse", "action": "INFO" } ],
                                              "supersedeItem": true,
                                              "supersedeItemNumber": "70008422",
                                              "supersedeItemUrl": "/parts/p/70008422",
                                              "erpEnvironment": "AA",
                                              "itemClass": "COMM",
                                              "itemWidth": 3.0
                                            }
                                          ],
                                          "customerNumber": "1200201"
                                        }"""
                        )
                )
        )
        @ApiResponse(responseCode = "400", description = "Validation failed, body is malformed, or required X-Customer-Number header is missing",
                content = @Content(schema = @Schema(implementation = ErrorResponse.class),
                        examples = { @ExampleObject(name = "missing-item-number", summary = "itemNumber missing", value = """
                                {
                                  "title": "Bad Request",
                                  "status": 400,
                                  "errorMessage": "The request contains 1 invalid field.",
                                  "errorDetails": [
                                    { "field": "itemDetails[0].itemNumber", "message": "must not be blank" }
                                  ]
                                }"""),
                        @ExampleObject(name = "missing-header", summary = "X-Customer-Number header missing", value = """
                                {
                                  "title": "Bad Request",
                                  "status": 400,
                                  "errorMessage": "Required header 'X-Customer-Number' is missing"
                                }""") }))
        @ApiResponse(responseCode = "502", description = "Downstream service is unavailable",
                content = @Content(schema = @Schema(implementation = ErrorResponse.class),
                        examples = @ExampleObject(name = "downstream-unreachable", summary = "Downstream did not respond", value = """
                                {
                                  "title": "Bad Gateway",
                                  "status": 502,
                                  "errorMessage": "External service invocation failed"
                                }""")))
        ItemInfoResponse getItemInfo(ItemInfoRequest request, String customerNumber);
}

