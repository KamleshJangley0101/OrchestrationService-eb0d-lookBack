package com.jlg.orchestration.mapper.wholegoods;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.jlg.orchestration.dto.inbound.wholegoods.BirthCertificateResponse;
import com.jlg.orchestration.dto.outbound.wholegoods.MachineDetailsResponse;
import com.jlg.orchestration.dto.outbound.wholegoods.MachineSpecResponse;

class BirthCertificateMapperTest {

	private final BirthCertificateMapper mapper = Mappers.getMapper(BirthCertificateMapper.class);

	// WholeGoods sends "00000000" when there is no warranty date; the client gets an empty string.
	@Test
	void toWarrantyDate_allZeros_returnsEmptyString() {
		assertThat(mapper.toWarrantyDate("00000000")).isEmpty();
	}

	@Test
	void toWarrantyDate_validDate_isReturned() {
		assertThat(mapper.toWarrantyDate("20260928")).isEqualTo("2026-09-28");
	}

	@Test
	void toWarrantyDate_wholeGoodsFormat_isReformatted() {
		assertThat(mapper.toWarrantyDate("20000505")).isEqualTo("2000-05-05");
	}

	// Unparseable input is passed through unchanged rather than failing the response.
	@Test
	void toWarrantyDate_unparseable_isPassedThrough() {
		assertThat(mapper.toWarrantyDate("2026-09-28")).isEqualTo("2026-09-28");
	}

	@Test
	void toWarrantyDate_nullOrBlank_returnsNull() {
		assertThat(mapper.toWarrantyDate(null)).isNull();
		assertThat(mapper.toWarrantyDate("  ")).isNull();
	}

	// Fields without data must be returned as empty strings, never hidden.
	@Test
	void response_fieldsWithoutData_areSerializedAsEmpty() {
		BirthCertificateResponse response = new BirthCertificateResponse(
				"SN1", "JLG", null, null, null, null, null,
				null, null, null, null, null);

		JsonNode json = new ObjectMapper().valueToTree(response);

		for (String field : new String[] { "equipModel", "productCode", "warrantyExpDate", "equipLength",
				"equipWidth", "equipHeight" }) {
			assertThat(json.has(field)).as(field).isTrue();
			assertThat(json.get(field).asText()).as(field).isEmpty();
		}
		assertThat(json.size()).isEqualTo(12);
		assertThat(json.has("rmPoNum")).isFalse();
		assertThat(json.has("dryWeight")).isFalse();
		assertThat(json.has("metricsUom")).isFalse();
	}

	@Test
	void toBirthCertificate_mapsProductCodeFromMachineDetails() {
		MachineDetailsResponse details = new MachineDetailsResponse(
				"0200008054", "CM2033", "1992", "0", " 1930ES ", null, "20000505", null);

		BirthCertificateResponse response = mapper.toBirthCertificate(details, null);

		assertThat(response.productCode()).isEqualTo("1930ES");
		assertThat(response.pvcCode()).isEqualTo("0");
		assertThat(response.warrantyExpDate()).isEqualTo("2000-05-05");
	}

	@Test
	void toBirthCertificate_missingProductCode_isEmpty() {
		MachineDetailsResponse details = new MachineDetailsResponse(
				"0200008054", "CM2033", "1992", "0", "  ", null, null, null);

		assertThat(mapper.toBirthCertificate(details, null).productCode()).isEmpty();
	}

	// When getMachineSpecs fails (e.g. read timeout) the service passes a null spec record:
	// identity is still returned and spec fields are empty.
	@Test
	void toBirthCertificate_noSpecRecord_specFieldsEmpty() {
		MachineDetailsResponse details = new MachineDetailsResponse(
				"0200008054", "CM2033", "1992", "0", "1930ES", null, "20000505", null);

		BirthCertificateResponse response = mapper.toBirthCertificate(details, null);

		assertThat(response.serialNum()).isEqualTo("0200008054");
		assertThat(response.equipLength()).isEmpty();
		assertThat(response.equipWidth()).isEmpty();
		assertThat(response.equipHeight()).isEmpty();
	}

	@Test
	void machineDetails_deserializesProductCode() throws Exception {
		MachineDetailsResponse details = new ObjectMapper().readValue(
				"{\"serialNumber\":\"0200008054\",\"productCode\":\"1930ES\",\"unknown\":1}",
				MachineDetailsResponse.class);

		assertThat(details.productCode()).isEqualTo("1930ES");
	}

	// Trimmed copy of a real getMachineSpecs payload (attributes live under MachineSpecClassification).
	private static final String SPECS_JSON = "{\"@odata.context\":\"https://example/$metadata\",\"value\":[{"
				+ "\"@odata.type\":\"#PTC.DocMgmt.MachineSpec\",\"ChangeStatus\":null,\"ModelNumber\":\"1200sjp\",\"Latest\":true,"
				+ "\"State\":{\"Value\":\"INWORK\",\"Display\":\"In Work\"},"
				+ "\"MachineSpecClassification\":{\"ClfNodeInternalName\":\"EnginePoweredBoomSpecs\",\"ClassificationAttributes\":["
				+ "{\"InternalName\":\"StowedLength\",\"Value\":null,\"DisplayValue\":null},"
				+ "{\"InternalName\":\"MachineWidth\",\"Value\":\"2.4892 m\",\"DisplayValue\":\"98 in\"},"
				+ "{\"InternalName\":\"MachineLengthTransport\",\"Value\":\"10.6172 m\",\"DisplayValue\":\"418 in\"},"
				+ "{\"InternalName\":\"MachineHeight\",\"Value\":\"3.048 m\",\"DisplayValue\":\"120 in\"},"
				+ "{\"InternalName\":\"MachineLength\",\"Value\":\"13.6652 m\",\"DisplayValue\":\"538 in\"}]},"
				+ "\"NativeUnitSystem\":{\"Value\":\"Imperial\",\"Display\":\"Imperial\"}}],\"@odata.nextLink\":null}";

	@Test
	void toBirthCertificate_mapsDimensionsFromRealSpecsPayload() throws Exception {
		MachineSpecResponse specs = new ObjectMapper().readValue(SPECS_JSON, MachineSpecResponse.class);
		MachineDetailsResponse details = new MachineDetailsResponse(
				"0300123456", "1200SJP", "2024", "0", "1200SJP", null, "20260928", null);

		BirthCertificateResponse response = mapper.toBirthCertificate(details, specs.value().get(0));

		assertThat(response.equipLength()).isEqualTo("538 in");
		assertThat(response.equipWidth()).isEqualTo("98 in");
		assertThat(response.equipHeight()).isEqualTo("120 in");
	}

	@Test
	void specAttr_fallsBackToSiValueWhenDisplayValueMissing() {
		var attrs = java.util.List.of(
				new MachineSpecResponse.ClassificationAttribute("MachineLength", "13.6652 m", null));

		assertThat(mapper.specAttr(attrs, "MachineLength")).isEqualTo("13.6652 m");
	}

	@Test
	void specAttr_nullValues_returnsNull() {
		var attrs = java.util.List.of(
				new MachineSpecResponse.ClassificationAttribute("MachineLength", null, null));

		assertThat(mapper.specAttr(attrs, "MachineLength")).isNull();
	}

	// engineSerialNum <- componentSerial[0].componentSerialNumber; vinNum <- vehicleId
	@Test
	void toBirthCertificate_mapsEngineSerialAndVinFromMachineDetailsJson() throws Exception {
		MachineDetailsResponse details = new ObjectMapper().readValue(
				"{\"serialNumber\":\"0300123456\",\"model\":\"1200SJP\",\"vehicleId\":\"1HGBH41JXMN109186\","
						+ "\"componentSerial\":[{\"componentSerialNumber\":\" ENG-778812 \"},"
						+ "{\"componentSerialNumber\":\"OTHER-1\"}]}",
				MachineDetailsResponse.class);

		BirthCertificateResponse response = mapper.toBirthCertificate(details, null);

		assertThat(response.engineSerialNum()).isEqualTo("ENG-778812");
		assertThat(response.vinNum()).isEqualTo("1HGBH41JXMN109186");
	}

	@Test
	void engineSerial_emptyOrMissing_returnsNull() {
		assertThat(mapper.engineSerial(null)).isNull();
		assertThat(mapper.engineSerial(java.util.List.of())).isNull();
		assertThat(mapper.engineSerial(java.util.List.of(
				new MachineDetailsResponse.ComponentSerial(null, null, "  ")))).isNull();
	}

	@Test
	void toBirthCertificate_missingComponentSerialAndVehicleId_areEmpty() {
		MachineDetailsResponse details = new MachineDetailsResponse(
				"0300123456", "1200SJP", "2024", "0", "1200SJP", null, null, null);

		BirthCertificateResponse response = mapper.toBirthCertificate(details, null);

		assertThat(response.engineSerialNum()).isEmpty();
		assertThat(response.vinNum()).isEmpty();
	}
}