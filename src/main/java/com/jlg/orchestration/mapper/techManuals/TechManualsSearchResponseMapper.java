package com.jlg.orchestration.mapper.techManuals;

import org.mapstruct.Mapper;

import com.jlg.orchestration.dto.inbound.techManuals.TechManualsSearchResponse;
import com.jlg.orchestration.dto.outbound.techManuals.TechManualsSearchResponse.TechPublication;
import com.jlg.orchestration.dto.outbound.techManuals.TechManualsSearchResponse.TechPublicationMapping;

@Mapper
public interface TechManualsSearchResponseMapper {

    TechManualsSearchResponse toClientResponse(
            com.jlg.orchestration.dto.outbound.techManuals.TechManualsSearchResponse response);

    TechManualsSearchResponse.TechPublicationMapping toClientMapping(TechPublicationMapping mapping);

    TechManualsSearchResponse.TechPublication toClientPublication(TechPublication publication);
}
