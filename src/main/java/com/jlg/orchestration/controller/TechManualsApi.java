package com.jlg.orchestration.controller;

import com.jlg.orchestration.dto.inbound.techManuals.UpdatedTechManualsResponse;
import com.jlg.orchestration.dto.inbound.techManuals.TechManualsSearchRequest;
import com.jlg.orchestration.dto.inbound.techManuals.TechManualsSearchResponse;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.enums.ParameterIn;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;

@Tag(name = "Tech Manuals", description = "Tech manuals endpoints")
public interface TechManualsApi {

    @Operation(
            summary = "Get updated tech manuals",
            description = "Returns updated tech manuals. X-Customer-Number and X-Customer-Type are required. "
                    + "X-Customer-Type must be Retail or Traditional (case-insensitive). "
                    + "Optional lookBack query parameter accepts 1 to 14 days (defaults to 3).")
    @ApiResponse(responseCode = "200", description = "Updated tech manuals returned successfully",
            content = @Content(schema = @Schema(implementation = UpdatedTechManualsResponse.class)))
    @ApiResponse(responseCode = "400",
            description = "X-Customer-Number or X-Customer-Type is missing or blank, X-Customer-Type is not Retail or Traditional, "
                    + "or lookBack is outside 1 to 14 or not an integer")
    UpdatedTechManualsResponse getUpdatedTechManuals(
            @Parameter(name = "X-Customer-Number", required = true) String customerNumber,
            @Parameter(name = "X-Customer-Type", required = true) String customerType,
            @Parameter(in = ParameterIn.QUERY, name = "lookBack", required = false,
                    description = "Number of days to look back for updated tech manuals (1 to 14); defaults to 3",
                    example = "3") Integer lookBack);

    @Operation(
            summary = "Search technology publications",
            description = "Returns technology publication mappings and publications for newly acquired machines. "
                    + "The machines array is required, contains 1 to 100 entries, and every machine field is required. "
                    + "X-Customer-Number and X-Customer-Type are required. X-Customer-Type must be Retail or Traditional (case-insensitive).")
    @ApiResponse(responseCode = "200", description = "Technology publications returned successfully",
            content = @Content(schema = @Schema(implementation = TechManualsSearchResponse.class)))
    @ApiResponse(responseCode = "400", description = "Missing or invalid customer header or malformed request")
    @ApiResponse(responseCode = "422", description = "One or more machines or machine fields are invalid")
    TechManualsSearchResponse searchUpdatedTechManuals(
            @Parameter(name = "X-Customer-Number", required = true) String customerNumber,
            @Parameter(name = "X-Customer-Type", required = true) String customerType,
            TechManualsSearchRequest searchCriteria);
}
