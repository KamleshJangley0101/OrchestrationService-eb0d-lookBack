package com.jlg.orchestration.controller;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import com.jlg.orchestration.dto.inbound.techManuals.TechManualsSearchRequest;
import com.jlg.orchestration.dto.inbound.techManuals.TechManualsSearchResponse;
import com.jlg.orchestration.dto.inbound.techManuals.UpdatedTechManualsResponse;
import com.jlg.orchestration.service.TechManualsService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/v1/tech-manuals")
public class TechManualsController implements TechManualsApi {

    private final TechManualsService techManualsService;

    private static final String CUSTOMER_NUMBER_HEADER = "X-Customer-Number";
    private static final String CUSTOMER_TYPE_HEADER = "X-Customer-Type";
    private static final String RETAIL_CUSTOMER_TYPE = "Retail";
    private static final String TRADITIONAL_CUSTOMER_TYPE = "Traditional";
    private static final int MIN_LOOK_BACK_DAYS = 1;
    private static final int MAX_LOOK_BACK_DAYS = 14;
    private static final String DEFAULT_LOOK_BACK_DAYS = "3";

    public TechManualsController(TechManualsService techManualsService) {
        this.techManualsService = techManualsService;
    }

    @Override
    @GetMapping("/updated")
    public UpdatedTechManualsResponse getUpdatedTechManuals(
            @RequestHeader(name = CUSTOMER_NUMBER_HEADER) String customerNumber,
            @RequestHeader(name = CUSTOMER_TYPE_HEADER) String customerType,
            @RequestParam(name = "lookBack", required = false, defaultValue = DEFAULT_LOOK_BACK_DAYS) Integer lookBack) {
        if (customerNumber == null || customerNumber.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Required header 'X-Customer-Number' must not be blank");
        }
        String resolvedCustomerType = resolveCustomerType(customerType);
        if (lookBack == null || lookBack < MIN_LOOK_BACK_DAYS || lookBack > MAX_LOOK_BACK_DAYS) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Query parameter 'lookBack' must be between 1 and 14");
        }
        return techManualsService.getUpdatedTechManuals(
                customerNumber.trim(), resolvedCustomerType, lookBack);
    }

    @Override
    @PostMapping("/search")
    public TechManualsSearchResponse searchUpdatedTechManuals(
            @RequestHeader(name = CUSTOMER_NUMBER_HEADER) String customerNumber,
            @RequestHeader(name = CUSTOMER_TYPE_HEADER) String customerType,
            @RequestBody @Valid TechManualsSearchRequest searchCriteria) {
        if (customerNumber == null || customerNumber.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Required header 'X-Customer-Number' must not be blank");
        }

        return techManualsService.searchUpdatedTechManuals(
                customerNumber.trim(), resolveCustomerType(customerType), searchCriteria);
    }

    /**
     * X-Customer-Type is required: it must not be blank and must be Retail or Traditional
     * (case-insensitive). The value is canonicalised before it is passed to the service.
     */
    private static String resolveCustomerType(String customerType) {
        if (customerType == null || customerType.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Required header 'X-Customer-Type' must not be blank");
        }
        String trimmed = customerType.trim();
        if (RETAIL_CUSTOMER_TYPE.equalsIgnoreCase(trimmed)) {
            return RETAIL_CUSTOMER_TYPE;
        }
        if (TRADITIONAL_CUSTOMER_TYPE.equalsIgnoreCase(trimmed)) {
            return TRADITIONAL_CUSTOMER_TYPE;
        }
        throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                "Header 'X-Customer-Type' must be Retail or Traditional");
    }
    
    
}
