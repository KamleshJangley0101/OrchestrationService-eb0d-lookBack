package com.jlg.orchestration.dto.outbound.wholegoods;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonAlias;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * Subset of the WholeGoods {@code getMachineDetails/{serialNumber}} response needed to build a
 * Birth Certificate. The wide downstream payload is tolerated via
 * {@link JsonIgnoreProperties}; only the fields consumed by the mapper are modelled.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record MachineDetailsResponse(
		String serialNumber,
		String model,
		String modelYear,
		String pvcCode,
		String productCode,
		String vehicleId,
		String endOfWarrantyDate,
		List<ComponentSerial> componentSerial) {

	/** A component serial entry; {@code componentSerial[0].componentSerialNumber} is the engine serial. */
	@JsonIgnoreProperties(ignoreUnknown = true)
	public record ComponentSerial(
			String componentType,
			String componentName,
			@JsonProperty("componentSerialNumber") @JsonAlias("serialNumber") String serialNumber) {
	}
}

