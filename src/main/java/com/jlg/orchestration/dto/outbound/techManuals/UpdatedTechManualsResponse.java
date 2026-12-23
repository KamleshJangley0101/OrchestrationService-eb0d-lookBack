package com.jlg.orchestration.dto.outbound.techManuals;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public record UpdatedTechManualsResponse(List<UpdatedTechManual> data) {

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record UpdatedTechManual(
            String documentName,
            List<String> documentType,
            String publicationNumber,
            String releaseDate,
            String modifiedDate,
            Boolean isNew,
            Boolean isUpdated,
            Boolean isMetaUpdated,
            String serialNumberRange,
            String serialNumberExcluded,
            String specialSerialNumber,
            List<String> pvcCode,
            List<String> productCode,
            List<String> modelNumber,
            List<String> manualCode,
            String revision,
            String language,
            String url) {
    }
}
