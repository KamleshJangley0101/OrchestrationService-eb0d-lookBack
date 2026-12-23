package com.jlg.orchestration.mapper.wholegoods;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.List;

import org.mapstruct.Mapper;
import org.mapstruct.Named;

import com.jlg.orchestration.dto.inbound.wholegoods.BirthCertificateResponse;
import com.jlg.orchestration.dto.outbound.wholegoods.MachineDetailsResponse;
import com.jlg.orchestration.dto.outbound.wholegoods.MachineSpecResponse;
import com.jlg.orchestration.dto.outbound.wholegoods.MachineSpecResponse.ClassificationAttribute;
import com.jlg.orchestration.dto.outbound.wholegoods.MachineSpecResponse.SpecRecord;

/**
 * MapStruct mapper that merges the WholeGoods {@link MachineDetailsResponse} (identity/ownership)
 * and {@link MachineSpecResponse} (engineering specs) into the client-facing
 * {@link BirthCertificateResponse}.
 *
 * <p>The mapper carries no business logic beyond {@code @Named} conversion helpers: date
 * normalization (mirroring {@code OrderDetailResponseMapper.toOrderDate}), engine-serial ([0]) and
 * spec-attribute selection, and blank→null normalization so empty "nice to have" fields are
 * dropped by {@code @JsonInclude(NON_NULL)}.
 */
@Mapper
public interface BirthCertificateMapper {

	/** Hardcoded equipment make for all Birth Certificates. */
	String EQUIP_MAKE_JLG = "JLG";


	/** Classification attribute internal names sourced from the specs response. */
	String ATTR_MACHINE_LENGTH = "MachineLength";
	String ATTR_MACHINE_WIDTH = "MachineWidth";
	String ATTR_MACHINE_HEIGHT = "MachineHeight";

	/** WholeGoods warranty date format, e.g. {@code 20260928}. */
	DateTimeFormatter WG_DATE = DateTimeFormatter.ofPattern("uuuuMMdd");

	/** Client warranty date format, e.g. {@code 2026-09-28}. */
	DateTimeFormatter CLIENT_DATE = DateTimeFormatter.ofPattern("uuuu-MM-dd");

	/**
	 * Builds the merged Birth Certificate contract. {@code specRecord} may be {@code null}
	 * (specs unavailable or enrichment failed), in which case the spec-sourced fields are omitted
	 * and the machine identity is still returned.
	 */
	default BirthCertificateResponse toBirthCertificate(MachineDetailsResponse details, SpecRecord specRecord) {
		MachineSpecResponse.MachineSpec spec = specRecord != null ? specRecord.machineSpec() : null;
		List<ClassificationAttribute> attrs = spec != null ? spec.classificationAttributes() : null;

		return new BirthCertificateResponse(
				blankToNull(details.serialNumber()),
				EQUIP_MAKE_JLG,
				blankToNull(details.model()),
				blankToNull(details.modelYear()),
				engineSerial(details.componentSerial()),
				blankToNull(details.pvcCode()),
				blankToNull(details.productCode()),
				blankToNull(details.vehicleId()),
				toWarrantyDate(details.endOfWarrantyDate()),
				specAttr(attrs, ATTR_MACHINE_LENGTH),
				specAttr(attrs, ATTR_MACHINE_WIDTH),
				specAttr(attrs, ATTR_MACHINE_HEIGHT));
	}

	/** Reformats the WholeGoods warranty date into the client format; {@code null} for blanks. */
	@Named("toWarrantyDate")
	default String toWarrantyDate(String warrantyDate) {
		if (warrantyDate == null || warrantyDate.isBlank()) {
			return null;
		}
		// WholeGoods sends all zeros (e.g. "00000000") when there is no warranty date
		if (warrantyDate.trim().matches("0+")) {
			return "";
		}
		try {
			return LocalDate.parse(warrantyDate.trim(), WG_DATE).format(CLIENT_DATE);
		} catch (DateTimeParseException ex) {
			return warrantyDate;
		}
	}

	/** Returns {@code componentSerial[0].componentSerialNumber} (the engine serial), or {@code null}. */
	@Named("engineSerial")
	default String engineSerial(List<MachineDetailsResponse.ComponentSerial> components) {
		if (components == null || components.isEmpty() || components.get(0) == null) {
			return null;
		}
		return normalize(components.get(0).serialNumber());
	}

	/**
	 * Returns the attribute matching {@code internalName}, preferring {@code DisplayValue} (native
	 * unit, e.g. {@code "538 in"}) and falling back to the SI {@code Value} (e.g. {@code "13.6652 m"}).
	 */
	@Named("specAttr")
	default String specAttr(List<ClassificationAttribute> attributes, String internalName) {
		if (attributes == null) {
			return null;
		}
		return attributes.stream()
				.filter(a -> a != null && internalName.equalsIgnoreCase(a.internalName()))
				.map(a -> normalize(a.displayValue()) != null ? normalize(a.displayValue()) : normalize(a.value()))
				.filter(v -> v != null)
				.findFirst()
				.orElse(null);
	}


	/** Normalizes a blank string to {@code null} (serialized as {@code null} in the response). */
	@Named("blankToNull")
	default String blankToNull(String value) {
		return normalize(value);
	}

	static String normalize(String value) {
		if (value == null || value.isBlank()) {
			return null;
		}
		return value.trim();
	}
}

