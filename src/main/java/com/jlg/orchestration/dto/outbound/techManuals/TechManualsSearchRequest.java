package com.jlg.orchestration.dto.outbound.techManuals;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public record TechManualsSearchRequest(List<TechManualMachine> machines) {

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record TechManualMachine(
            String serialNumber,
            String pvcCode,
            String productCode,
            String modelNumber) {
    }
}
