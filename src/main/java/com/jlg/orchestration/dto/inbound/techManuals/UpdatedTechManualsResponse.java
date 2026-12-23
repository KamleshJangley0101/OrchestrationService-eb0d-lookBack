package com.jlg.orchestration.dto.inbound.techManuals;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonInclude;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record UpdatedTechManualsResponse(List<UpdatedTechManual> data) {
}
