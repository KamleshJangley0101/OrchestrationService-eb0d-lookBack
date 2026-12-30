package com.jlg.orchestration.service;

import java.util.List;

import org.mapstruct.factory.Mappers;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;


import com.jlg.orchestration.client.RestApiClient;
import com.jlg.orchestration.dto.inbound.techManuals.UpdatedTechManualsResponse;
import com.jlg.orchestration.dto.inbound.techManuals.TechManualsSearchRequest;
import com.jlg.orchestration.dto.inbound.techManuals.TechManualsSearchResponse;
import com.jlg.orchestration.mapper.techManuals.UpdatedTechManualsResponseMapper;
import com.jlg.orchestration.mapper.techManuals.TechManualsSearchRequestMapper;
import com.jlg.orchestration.mapper.techManuals.TechManualsSearchResponseMapper;

@Service
public class TechManualsService {

    private static final String TECH_MANUALS_UPDATED_API = "tech-manuals-updated";
    private static final String TECH_MANUALS_SEARCH_API = "tech-manuals-search";
    private static final int DEFAULT_LOOK_BACK_DAYS = 3;

    private static final UpdatedTechManualsResponseMapper MAPPER =
            Mappers.getMapper(UpdatedTechManualsResponseMapper.class);
    private static final TechManualsSearchRequestMapper SEARCH_REQUEST_MAPPER =
            Mappers.getMapper(TechManualsSearchRequestMapper.class);
    private static final TechManualsSearchResponseMapper SEARCH_MAPPER =
            Mappers.getMapper(TechManualsSearchResponseMapper.class);

    private final RestApiClient apiClient;
    private final String gatewayApisBaseUrl;

    public TechManualsService(RestApiClient apiClient,
                              @Value("${gateway-apis.base-url}") String gatewayApisBaseUrl) {
        this.apiClient = apiClient;
        this.gatewayApisBaseUrl = gatewayApisBaseUrl;
    }

    public com.jlg.orchestration.dto.inbound.techManuals.UpdatedTechManualsResponse getUpdatedTechManuals(
            String customerNumber, String customerType, Integer lookBack) {
        int effectiveLookBack = lookBack != null ? lookBack : DEFAULT_LOOK_BACK_DAYS;
        com.jlg.orchestration.dto.outbound.techManuals.UpdatedTechManualsResponse outboundResponse =
                apiClient.get(
                        gatewayApisBaseUrl,
                        TECH_MANUALS_UPDATED_API,
                        com.jlg.orchestration.dto.outbound.techManuals.UpdatedTechManualsResponse.class,
                        effectiveLookBack);
        if (outboundResponse == null) {
            return new com.jlg.orchestration.dto.inbound.techManuals.UpdatedTechManualsResponse(List.of());
        }
        return MAPPER.toClientResponse(outboundResponse);
    }

    public TechManualsSearchResponse searchUpdatedTechManuals(
            String customerNumber,
            String customerType,
            TechManualsSearchRequest request) {
        com.jlg.orchestration.dto.outbound.techManuals.TechManualsSearchRequest outboundRequest =
                SEARCH_REQUEST_MAPPER.toOutboundRequest(request);

        com.jlg.orchestration.dto.outbound.techManuals.TechManualsSearchResponse outboundResponse =
                apiClient.post(
                        gatewayApisBaseUrl,
                        TECH_MANUALS_SEARCH_API,
                        outboundRequest,
                        com.jlg.orchestration.dto.outbound.techManuals.TechManualsSearchResponse.class);

        if (outboundResponse == null) {
            return new TechManualsSearchResponse(List.of(), List.of());
        }
        return SEARCH_MAPPER.toClientResponse(outboundResponse);
    }
}
