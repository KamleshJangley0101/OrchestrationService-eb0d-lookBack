package com.jlg.orchestration.mapper.techManuals;

import org.mapstruct.Mapper;

@Mapper
public interface UpdatedTechManualsResponseMapper {

    com.jlg.orchestration.dto.inbound.techManuals.UpdatedTechManualsResponse toClientResponse(
            com.jlg.orchestration.dto.outbound.techManuals.UpdatedTechManualsResponse response);

    com.jlg.orchestration.dto.inbound.techManuals.UpdatedTechManual toClientManual(
            com.jlg.orchestration.dto.outbound.techManuals.UpdatedTechManualsResponse.UpdatedTechManual manual);
}
