package com.jlg.orchestration.controller;

import com.jlg.orchestration.dto.inbound.tax.TaxRequest;
import com.jlg.orchestration.dto.inbound.tax.TaxResponse;
import com.jlg.orchestration.service.TaxService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/tax")
public class TaxController implements TaxApi{

    private final TaxService taxService;

    public TaxController(TaxService taxService){
        this.taxService = taxService;
    }

    @Override
    @PostMapping("/calculate")
    public TaxResponse calculateTax(@Valid @RequestBody TaxRequest request, @RequestHeader("X-Customer-Number") String customerNumber){
        return taxService.calculateTax(request,customerNumber);
    }
}
