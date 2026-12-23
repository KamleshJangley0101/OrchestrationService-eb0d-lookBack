package com.jlg.orchestration.dto.inbound.techManuals;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonInclude;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record TechManualsSearchResponse(
        List<TechPublicationMapping> mapping,
        List<TechPublication> techPubs) {

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record TechPublicationMapping(
            String serialNumber,
            String pvcCode,
            String modelNumber,
            String productCode,
            List<String> techPubs) {
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record TechPublication(
            String documentName,
            List<String> documentType,
            String publicationNumber,
            String releaseDate,
            String modifiedDate,
            List<String> pvcCode,
            List<String> productCode,
            List<String> modelNumber,
            String serialNumberRange,
            String serialNumberExcluded,
            String specialSerialNumber,
            List<String> manualCode,
            String revision,
            String language,
            String url) {
    }
}
