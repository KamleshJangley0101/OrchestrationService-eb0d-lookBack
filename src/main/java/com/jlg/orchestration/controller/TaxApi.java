package com.jlg.orchestration.controller;

import com.jlg.orchestration.dto.inbound.error.ErrorResponse;
import com.jlg.orchestration.dto.inbound.tax.TaxRequest;
import com.jlg.orchestration.dto.inbound.tax.TaxResponse;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;

@Tag(name = "Tax", description = "Calculate item and freight tax before order submission")
public interface TaxApi {
    @Operation(summary = "Calculate tax", description = "Calculate tax for each submitted item line and the freight quote.",
            requestBody = @io.swagger.v3.oas.annotations.parameters.RequestBody(required = true, content = @Content(mediaType = "application/json",
                    schema = @Schema(implementation = TaxRequest.class))))

    @ApiResponse(responseCode = "200", description = "Tax calculated successfully",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = TaxResponse.class)))

    @ApiResponse(responseCode = "400", description = "Invalid or missing tax request fields",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))

    @ApiResponse(responseCode = "401", description = "Authentication is missing or invalid",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))

    @ApiResponse(responseCode = "403", description = "Customer is not authorized for the ship-to location",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))

    @ApiResponse(responseCode = "500", description = "Unexpected tax service failure",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))

     TaxResponse calculateTax(TaxRequest request, @Parameter(name = "X-Customer-Number",description = "Customer number supplied by gateway", required = true) String customerNumber);
}
