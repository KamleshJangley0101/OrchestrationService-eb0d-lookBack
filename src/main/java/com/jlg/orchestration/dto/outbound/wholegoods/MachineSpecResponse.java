package com.jlg.orchestration.dto.outbound.wholegoods;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonAlias;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * Subset of the WholeGoods {@code getMachineSpecs?uom=&modelNumber=} OData response needed to
 * build a Birth Certificate. Engineering specifications are nested under the OData {@code value[]}
 * envelope, with attributes under {@code MachineSpecClassification.ClassificationAttributes[]}.
 * The wide/churning downstream payload is tolerated via {@link JsonIgnoreProperties}; only the
 * fields consumed by the mapper are modelled.
 *
 * <p>Note: the known {@code ChangeStatus} quirk (String vs. object) is deliberately not
 * modelled, as the Birth Certificate does not depend on it.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record MachineSpecResponse(
			@JsonProperty("value") List<SpecRecord> value) {

	/** A single spec record within the OData {@code value[]} envelope. */
	@JsonIgnoreProperties(ignoreUnknown = true)
	public record SpecRecord(
			@JsonProperty("Latest") Boolean latest,
			@JsonProperty("ModelNumber") String modelNumber,
			@JsonProperty("NativeUnitSystem") NativeUnitSystem nativeUnitSystem,
			@JsonProperty("MachineSpecClassification") @JsonAlias("MachineSpec") MachineSpec machineSpec) {
	}

	/** The native unit system descriptor, e.g. {@code {"Value":"Imperial"}}. */
	@JsonIgnoreProperties(ignoreUnknown = true)
	public record NativeUnitSystem(
			@JsonProperty("Value") String value) {
	}

	/** The {@code MachineSpecClassification} node holding the classification attributes. */
	@JsonIgnoreProperties(ignoreUnknown = true)
	public record MachineSpec(
			@JsonProperty("ClassificationAttributes") List<ClassificationAttribute> classificationAttributes) {
	}

	/**
	 * A single classification attribute, e.g.
	 * {@code {"InternalName":"MachineLength","Value":"13.6652 m","DisplayValue":"538 in"}}.
	 * {@code Value} is always SI; {@code DisplayValue} is in the record's native unit system.
	 */
	@JsonIgnoreProperties(ignoreUnknown = true)
	public record ClassificationAttribute(
			@JsonProperty("InternalName") String internalName,
			@JsonProperty("Value") String value,
			@JsonProperty("DisplayValue") String displayValue) {
	}
}