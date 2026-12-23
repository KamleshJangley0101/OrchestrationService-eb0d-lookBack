package com.jlg.orchestration.service;

import java.util.Comparator;
import java.util.List;

import org.mapstruct.factory.Mappers;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import com.jlg.orchestration.client.RestApiClient;
import com.jlg.orchestration.dto.inbound.wholegoods.BirthCertificateResponse;
import com.jlg.orchestration.dto.inbound.wholegoods.Uom;
import com.jlg.orchestration.dto.outbound.wholegoods.MachineDetailsResponse;
import com.jlg.orchestration.dto.outbound.wholegoods.MachineSpecResponse;
import com.jlg.orchestration.dto.outbound.wholegoods.MachineSpecResponse.SpecRecord;
import com.jlg.orchestration.exception.OutboundApiException;
import com.jlg.orchestration.mapper.wholegoods.BirthCertificateMapper;

/**
 * Orchestrates the Birth Certificate flow by sequentially invoking two WholeGoods services —
 * {@code getMachineDetails} (primary identity) then {@code getMachineSpecs} (enrichment) — and
 * merging their responses into a single, trimmed {@link BirthCertificateResponse}.
 *
 * <p>If the machine is not found, a 404 is returned and the specs call is skipped. If the specs
 * enrichment fails but the identity exists, the identity is returned with specifications omitted.
 */
@Service
public class BirthCertificateService {

	private static final Logger logger = LoggerFactory.getLogger(BirthCertificateService.class);

	private static final String MACHINE_DETAILS_API = "machine-details";
	private static final String MACHINE_SPECS_API = "machine-specs";
	static final String MACHINE_NOT_FOUND = "Machine not found";

	private static final BirthCertificateMapper MAPPER = Mappers.getMapper(BirthCertificateMapper.class);

	private final RestApiClient apiClient;
	private final String gatewayApisBaseUrl;

	/**
	 * @param apiClient          HTTP client used to invoke downstream WholeGoods endpoints
	 * @param gatewayApisBaseUrl base URL for Gateway (WholeGoods) calls (bound from {@code gateway-apis.base-url})
	 */
	public BirthCertificateService(RestApiClient apiClient,
			@Value("${gateway-apis.base-url}") String gatewayApisBaseUrl) {
		this.apiClient = apiClient;
		this.gatewayApisBaseUrl = gatewayApisBaseUrl;
	}

	/**
	 * Assembles a Birth Certificate for the given serial number.
	 *
	 * @param serialNumber machine serial number; trimmed and upper-cased before the downstream call
	 * @param uom          unit of measure for the specs enrichment call; defaults to {@code IMPERIAL}
	 * @return the merged, client-facing Birth Certificate
	 * @throws ResponseStatusException 404 with {@value #MACHINE_NOT_FOUND} if the machine is unknown
	 * @throws OutboundApiException    if the identity call otherwise fails
	 */
	public BirthCertificateResponse getBirthCertificate(String serialNumber, Uom uom) {
		String normalizedSerial = serialNumber.trim().toUpperCase();
		Uom resolvedUom = uom != null ? uom : Uom.IMPERIAL;

		MachineDetailsResponse details = fetchMachineDetails(normalizedSerial);

		SpecRecord specRecord = fetchSpecRecord(details.model(), resolvedUom);

		return MAPPER.toBirthCertificate(details, specRecord);
	}

	/** Calls getMachineDetails; translates a downstream 404 into a client 404 and short-circuits. */
	private MachineDetailsResponse fetchMachineDetails(String serialNumber) {
		try {
			MachineDetailsResponse details = apiClient.get(
					gatewayApisBaseUrl, MACHINE_DETAILS_API, MachineDetailsResponse.class, serialNumber);
			if (details == null || details.serialNumber() == null) {
				throw new ResponseStatusException(HttpStatus.NOT_FOUND, MACHINE_NOT_FOUND);
			}
			return details;
		} catch (OutboundApiException ex) {
			if (ex.getStatusCode() == HttpStatus.NOT_FOUND.value()) {
				throw new ResponseStatusException(HttpStatus.NOT_FOUND, MACHINE_NOT_FOUND, ex);
			}
			throw ex;
		}
	}

	/**
	 * Calls getMachineSpecs for the model and selects the appropriate spec record. On any failure
	 * (or absent model/value) returns {@code null} so the identity is returned with specs omitted.
	 */
	private SpecRecord fetchSpecRecord(String model, Uom uom) {
		if (model == null || model.isBlank()) {
			return null;
		}
		try {
			MachineSpecResponse specs = apiClient.get(
					gatewayApisBaseUrl, MACHINE_SPECS_API, MachineSpecResponse.class, uom.name(), model);
			return selectSpecRecord(specs, model);
		} catch (RuntimeException ex) {
			// enrichment is best-effort: log and fall back to an identity-only response (HTTP 200)
			logger.warn("Specs enrichment failed for model {}: {}", model, ex.getMessage());
			return null;
		}
	}

	/**
	 * Selects the spec record: prefer {@code latest == true}; among those prefer one matching the
	 * request model number; otherwise fall back to {@code value[0]}. Returns {@code null} if empty.
	 */
	private SpecRecord selectSpecRecord(MachineSpecResponse specs, String model) {
		List<SpecRecord> records = specs != null ? specs.value() : null;
		if (records == null || records.isEmpty()) {
			return null;
		}
		return records.stream()
				.filter(r -> r != null && Boolean.TRUE.equals(r.latest()))
				.min(Comparator.comparing(r -> model.equalsIgnoreCase(r.modelNumber()) ? 0 : 1))
				.orElse(records.get(0));
	}
}

