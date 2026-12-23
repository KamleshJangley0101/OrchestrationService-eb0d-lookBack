package com.jlg.orchestration.controller;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.jlg.orchestration.dto.inbound.shippingInfo.ShippingInfoRequest;
import com.jlg.orchestration.dto.inbound.shippingInfo.ShippingInfoResponse;
import com.jlg.orchestration.service.ShippingService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/v1/shipping")
public class ShippingController implements ShippingApi {

	private final ShippingService shippingService;

	public ShippingController(ShippingService shippingService) {
		this.shippingService = shippingService;
	}

	@Override
	@PostMapping("/shipping-options")
	public ShippingInfoResponse getShippingInfo(
			@Valid @RequestBody ShippingInfoRequest request,
			@RequestHeader("X-Customer-Number") String customerNumber) {
		return shippingService.getShippingInfo(request, customerNumber);
	}
}

