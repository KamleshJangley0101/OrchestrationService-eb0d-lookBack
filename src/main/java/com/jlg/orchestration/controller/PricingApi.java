package com.jlg.orchestration.controller;

import com.jlg.orchestration.dto.inbound.pricing.PricingRequest;
import com.jlg.orchestration.dto.inbound.pricing.PricingResponse;
import com.jlg.orchestration.dto.inbound.error.ErrorResponse;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;

@Tag(name = "Pricing", description = "Pricing for requested items")
public interface PricingApi {

    @Operation(
            summary = "Get Price",
            description = "Returns pricing for the requested items and customer.",
            requestBody = @io.swagger.v3.oas.annotations.parameters.RequestBody(
                    required = true,
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = PricingRequest.class),
                            examples = @ExampleObject(
                                    name = "single-item",
                                    summary = "Get price for a single item",
                                    value = """
                                            {
                                                "salesType": "S10",
                                                "itemDetails":[
                                                    {
                                                        "itemNumber":"000014",
                                                        "quantity": 1
                                                    }
                                                ]
                                            }"""
                            )
                    )
            )
    )
    @ApiResponse(responseCode = "200", description = "Pricing returned successfully",
            content = @Content(
                    schema = @Schema(implementation = PricingResponse.class)

                    )
            )

    @ApiResponse(responseCode = "400", description = "Validation failed, body is malformed, or required X-Customer-Number header is missing",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))

    @ApiResponse(responseCode = "502", description = "Downstream pricing invocation failed",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class),
                    examples = @ExampleObject(name = "ole-unreachable", summary = "OLE service did not respond", value = """
				{
				  "title": "Bad Gateway",
				  "status": 502,
				  "errorMessage": "External service invocation failed"
				}""")))
    PricingResponse getPrice(PricingRequest request, String customerNumber);
}


