package com.jlg.orchestration.controller;

import com.jlg.orchestration.dto.inbound.error.ErrorResponse;
import com.jlg.orchestration.dto.inbound.wholegoods.BirthCertificateResponse;
import com.jlg.orchestration.dto.inbound.wholegoods.Uom;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.enums.ParameterIn;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.NotBlank;


@Tag(name = "Birth Certificate",
	description = "Assembles a machine's identity, ownership, warranty and engineering specifications")
public interface BirthCertificateApi {

	@Operation(
		summary = "Get a machine Birth Certificate",
		description = "Orchestrates WholeGoods getMachineDetails (identity) and getMachineSpecs "
			+ "(engineering specifications) and returns a trimmed, stable client contract. "
			+ "If specs enrichment fails, the machine identity is still returned with specifications omitted.",
		parameters = {
			@Parameter(in = ParameterIn.QUERY, name = "serialNumber", required = true,
				description = "Machine serial number; trimmed and upper-cased before the downstream call",
				example = "0300123456"),
			@Parameter(in = ParameterIn.QUERY, name = "uom", required = false,
				description = "Unit of measure for the specs call; defaults to IMPERIAL",
				example = "IMPERIAL")
		}
	)
	@ApiResponse(responseCode = "200", description = "Birth Certificate retrieved successfully",
		content = @Content(
			schema = @Schema(implementation = BirthCertificateResponse.class),
			examples = @ExampleObject(
				name = "birth-certificate",
				summary = "Machine identity enriched with specifications",
				value = """
					{
					  "serialNum": "0300123456",
					  "equipMake": "JLG",
					  "equipModel": "1930ES",
					  "equipModelYear": "2024",
					  "engineSerialNum": "ENG-778812",
					  "pvcCode": "PVC-01",
					  "productCode": "1930ES",
					  "vinNum": "1HGBH41JXMN109186",
					  "warrantyExpDate": "2026-09-28",
					  "equipLength": "538 in",
					  "equipWidth": "98 in",
					  "equipHeight": "120 in"
					}"""
			)
		)
	)
	@ApiResponse(responseCode = "400", description = "serialNumber query parameter is missing or blank",
		content = @Content(schema = @Schema(implementation = ErrorResponse.class),
			examples = @ExampleObject(name = "missing-serial", summary = "serialNumber missing/blank", value = """
				{
				  "title": "Bad Request",
				  "status": 400,
				  "errorMessage": "Required parameter 'serialNumber' is missing"
				}""")))
	@ApiResponse(responseCode = "404", description = "No machine found for the serial number",
		content = @Content(schema = @Schema(implementation = ErrorResponse.class),
			examples = @ExampleObject(name = "machine-not-found", summary = "Machine not found", value = """
				{
				  "title": "Not Found",
				  "status": 404,
				  "errorMessage": "Machine not found"
				}""")))
	@ApiResponse(responseCode = "502", description = "Downstream WholeGoods service is unavailable",
		content = @Content(schema = @Schema(implementation = ErrorResponse.class),
			examples = @ExampleObject(name = "wholegoods-unreachable", summary = "WholeGoods did not respond", value = """
				{
				  "title": "Bad Gateway",
				  "status": 502,
				  "errorMessage": "External service invocation failed"
				}""")))
	BirthCertificateResponse getBirthCertificate(String serialNumber, Uom uom);
}

