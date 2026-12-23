package com.jlg.orchestration.mapper.techManuals;

import org.mapstruct.Mapper;

import com.jlg.orchestration.dto.inbound.techManuals.TechManualsSearchRequest;
import com.jlg.orchestration.dto.outbound.techManuals.TechManualsSearchRequest.TechManualMachine;

@Mapper
public interface TechManualsSearchRequestMapper {

    com.jlg.orchestration.dto.outbound.techManuals.TechManualsSearchRequest toOutboundRequest(
            TechManualsSearchRequest request);

    TechManualMachine toOutboundMachine(
            TechManualsSearchRequest.TechManualMachine machine);
}
