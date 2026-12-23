package com.jlg.orchestration.controller;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.RequestHeader;

import com.jlg.orchestration.dto.inbound.addresses.AddressSearchRequest;
import com.jlg.orchestration.dto.inbound.addresses.AddressSearchResponse;
import com.jlg.orchestration.service.AddressService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/v1/addresses")
public class AddressController implements AddressApi {

	private final AddressService addressService;

	public AddressController(AddressService addressService) {
		this.addressService = addressService;
	}

	@Override
	@PostMapping("/search")
	public AddressSearchResponse search(
			@Valid @RequestBody AddressSearchRequest request,
			@RequestHeader(value = "X-Customer-Number", required = false) String customerNumberHeader) {
		return addressService.searchAddresses(request, customerNumberHeader);
	}
}
