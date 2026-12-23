package com.jlg.orchestration.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.validation.annotation.Validated;

import com.jlg.orchestration.dto.inbound.wholegoods.BirthCertificateResponse;
import com.jlg.orchestration.dto.inbound.wholegoods.Uom;
import com.jlg.orchestration.service.BirthCertificateService;


/**
 * Exposes the Birth Certificate endpoint:
 * {@code GET /orchestration/api/v1/wholegoods/birth-certificate}.
 */
@RestController
@Validated
@RequestMapping("/api/v1/wholegoods")
public class BirthCertificateController implements BirthCertificateApi {

	private final BirthCertificateService birthCertificateService;

	public BirthCertificateController(BirthCertificateService birthCertificateService) {
		this.birthCertificateService = birthCertificateService;
	}

	@Override
	@GetMapping("/birth-certificate")
	public BirthCertificateResponse getBirthCertificate(
			@RequestParam String serialNumber,
			@RequestParam(required = false, defaultValue = "IMPERIAL") Uom uom) {
		return birthCertificateService.getBirthCertificate(serialNumber, uom);
	}
}


