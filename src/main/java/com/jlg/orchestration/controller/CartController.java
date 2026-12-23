package com.jlg.orchestration.controller;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.jlg.orchestration.dto.inbound.cartItemsAvailability.CartItemsAvailabilityRequest;
import com.jlg.orchestration.dto.inbound.cartItemsAvailability.CartItemsAvailabilityResponse;
import com.jlg.orchestration.service.CartService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/v1/cart")
public class CartController implements CartApi {

	private final CartService cartService;

	public CartController(CartService cartService) {
		this.cartService = cartService;
	}

	@Override
	@PostMapping("/items-availability")
	public CartItemsAvailabilityResponse getItemsAvailability(
			@Valid @RequestBody CartItemsAvailabilityRequest request,
			@RequestHeader("X-Customer-Number") String customerNumber) {
		return cartService.getItemsAvailability(request, customerNumber);
	}
}
