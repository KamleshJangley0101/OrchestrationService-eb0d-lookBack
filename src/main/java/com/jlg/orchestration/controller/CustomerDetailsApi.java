package com.jlg.orchestration.controller;

import com.jlg.orchestration.dto.inbound.error.ErrorResponse;
import com.jlg.orchestration.dto.inbound.customerDetails.CustomerDetailsResponse;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;

@Tag(name = "Customers", description = "Customer configuration endpoints")
public interface CustomerDetailsApi {

    @Operation(summary = "Get customer details",
            description = "Returns customer configuration from ATG. "
                    + "The customer number is taken from the "
                    +"X-Customer-Number header.")
    @ApiResponse(responseCode = "200", description = "Customer details returned successfully",
            content = @Content(
                    mediaType = "application/json",
                    schema = @Schema(implementation = CustomerDetailsResponse.class),
                    examples = @ExampleObject(
                            name = "customer-details",
                            summary = "Customer configuration",
                            value = """
                                        {
                                            "customerNumber": "1001001",
                                            "customerName": "Sample Customer",
                                            "customerType": "retail",
                                            "defaultCurrencyCode": "USD",
                                            "allowStoreId": false,
                                            "storeIdRequired": false,
                                            "taxEnabled": true,
                                            "preventShipToZero": false,
                                            "allowChangeShipTo": true,
                                            "allowOrderComments": true,
                                            "showItemNet": false
                                        }
                                        """
                    )
            )
    )
    @ApiResponse(responseCode = "400",
    description = "Required X-Customer-Number header is missing",
    content = @Content(
            schema = @Schema(implementation = ErrorResponse.class),
            examples = @ExampleObject(
                    name = "missing-header",
                    summary = "X-Customer-Number header missing",
                    value = """
                            {
                              "title": "Bad Request",
                              "status": 400,
                              "errorMessage": "Required header 'X-Customer-Number' header missing",
                              "errorDetails": []
                            }
                            """
            )
    )
    )
    @ApiResponse(responseCode = "401",
            description = "Missing or invalid authorization token",
            content = @Content(
                    schema = @Schema(implementation = ErrorResponse.class)))

    @ApiResponse(responseCode = "403",
            description = "Access denied",
            content = @Content(
                    schema = @Schema(implementation = ErrorResponse.class)))

    @ApiResponse(responseCode = "429",
            description = "Request rate limit exceeded",
            content = @Content(
                    schema = @Schema(implementation = ErrorResponse.class)))

    @ApiResponse(responseCode = "500",
            description = "Internal server error",
            content = @Content(
                    schema = @Schema(implementation = ErrorResponse.class)))

    @ApiResponse(responseCode = "503",
            description = "Downstream service is unavailable",
            content = @Content(
                    schema = @Schema(implementation = ErrorResponse.class),
                    examples = @ExampleObject(
                            name = "service-unavailable",
                            value = """
                                    {
                              "title": "Service Unavailable",
                              "status": 503,
                              "errorMessage": "Downstream ATG Customer Details service is unavailable or timed out.",
                              "errorDetails": []
                              }
                              """
                    )
            )
    )

    @ApiResponse(responseCode = "504",
            description = "Downstream service timed out",
            content = @Content(
                    schema = @Schema(implementation = ErrorResponse.class)))
    CustomerDetailsResponse getCustomerDetails(
            String customerNumber);
}