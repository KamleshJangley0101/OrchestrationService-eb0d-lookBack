package com.jlg.orchestration.dto.inbound.wholegoods;

import static java.util.Objects.requireNonNullElse;

import com.fasterxml.jackson.annotation.JsonInclude;

/**
 * Client-facing Birth Certificate response returned by
 * {@code GET /api/v1/wholegoods/birth-certificate}.
 *
 * <p>Every field is always serialized. Fields without data are returned as {@code ""}
 * (never hidden). {@code equipMake} is hardcoded to {@code JLG}.
 */
@JsonInclude(JsonInclude.Include.ALWAYS)
public record BirthCertificateResponse(
		// Identity/ownership fields (from getMachineDetails)
		String serialNum,
		String equipMake,
		String equipModel,
		String equipModelYear,
		String engineSerialNum,
		String pvcCode,
		String productCode,
		String vinNum,
		String warrantyExpDate,
		// Spec fields (from getMachineSpecs)
		String equipLength,
		String equipWidth,
		String equipHeight) {

	public BirthCertificateResponse {
		// Required fields are always present
		serialNum = requireNonNullElse(serialNum, "");
		equipMake = requireNonNullElse(equipMake, "");
		equipModel = requireNonNullElse(equipModel, "");
		equipModelYear = requireNonNullElse(equipModelYear, "");
		engineSerialNum = requireNonNullElse(engineSerialNum, "");
		pvcCode = requireNonNullElse(pvcCode, "");
		productCode = requireNonNullElse(productCode, "");
		vinNum = requireNonNullElse(vinNum, "");
		// Nice-to-have fields are always present too (empty when no data)
		warrantyExpDate = requireNonNullElse(warrantyExpDate, "");
		equipLength = requireNonNullElse(equipLength, "");
		equipWidth = requireNonNullElse(equipWidth, "");
		equipHeight = requireNonNullElse(equipHeight, "");
	}
}

