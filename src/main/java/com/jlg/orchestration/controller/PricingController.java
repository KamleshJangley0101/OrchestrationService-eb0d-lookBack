package com.jlg.orchestration.controller;

import com.jlg.orchestration.dto.inbound.pricing.PricingRequest;
import com.jlg.orchestration.dto.inbound.pricing.PricingResponse;
import com.jlg.orchestration.service.PricingService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/pricing")
public class PricingController implements PricingApi {

    private final PricingService pricingService;

    public  PricingController(PricingService pricingService) {
        this.pricingService = pricingService;
    }

    @Override
    @PostMapping("/price")
    public PricingResponse getPrice(
            @Valid @RequestBody PricingRequest request,
            @RequestHeader("X-Customer-Number") String customerNumber) {

        return pricingService.getPrice(request, customerNumber);
    }
}
