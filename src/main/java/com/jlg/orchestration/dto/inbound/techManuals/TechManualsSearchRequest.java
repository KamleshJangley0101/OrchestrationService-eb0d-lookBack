package com.jlg.orchestration.dto.inbound.techManuals;

import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record TechManualsSearchRequest(
        @NotNull(message = "machines must not be null")
        @NotEmpty(message = "machines must not be empty")
        @Size(max = 100, message = "machines must contain no more than 100 machines")
        @Valid
        List<TechManualMachine> machines) {

    public record TechManualMachine(
            @NotBlank(message = "serialNumber must not be blank") String serialNumber,
            @NotBlank(message = "pvcCode must not be blank") String pvcCode,
            @NotBlank(message = "productCode must not be blank") String productCode,
            @NotBlank(message = "modelNumber must not be blank") String modelNumber) {
    }
}
