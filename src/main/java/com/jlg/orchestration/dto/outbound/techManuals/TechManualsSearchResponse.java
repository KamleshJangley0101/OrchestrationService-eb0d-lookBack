package com.jlg.orchestration.dto.outbound.techManuals;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public record TechManualsSearchResponse(
        List<TechPublicationMapping> mapping,
        List<TechPublication> techPubs) {

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record TechPublicationMapping(
            String serialNumber,
            String pvcCode,
            String modelNumber,
            String productCode,
            List<String> techPubs) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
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
