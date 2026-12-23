package com.jlg.orchestration.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import com.jlg.orchestration.dto.inbound.customerDetails.CustomerDetailsResponse;
import com.jlg.orchestration.service.CustomerDetailsService;

@RestController
@RequestMapping("/api/v1")
public class CustomerDetailsController implements CustomerDetailsApi{
    private final CustomerDetailsService customerDetailsService;

    public CustomerDetailsController(
            CustomerDetailsService customerDetailsService){
        this.customerDetailsService = customerDetailsService;
    }

    @Override
    @GetMapping("/customer-details")
    public CustomerDetailsResponse getCustomerDetails(
            @RequestHeader("X-Customer-Number") String customerNumber){

        if(customerNumber.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Required header 'X-Customer-Number' must not be blank");
        }

        return customerDetailsService.getCustomerDetails();
    }

}
