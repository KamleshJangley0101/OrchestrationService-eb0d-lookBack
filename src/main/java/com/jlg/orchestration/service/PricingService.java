package com.jlg.orchestration.service;

import org.mapstruct.factory.Mappers;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import com.jlg.orchestration.client.RestApiClient;
import com.jlg.orchestration.dto.inbound.pricing.PricingRequest;
import com.jlg.orchestration.mapper.pricing.PricingRequestMapper;
import com.jlg.orchestration.mapper.pricing.PricingResponseMapper;

@Service
public class PricingService {

    private static final String PRICING_API = "pricing";

    private static final PricingRequestMapper REQUEST_MAPPER = Mappers.getMapper(PricingRequestMapper.class);
    private static final PricingResponseMapper RESPONSE_MAPPER = Mappers.getMapper(PricingResponseMapper.class);

    private final RestApiClient apiClient;
    private final String oleApiBaseUrl;

    public PricingService(RestApiClient apiClient, @Value("${ole-apis.base-url}") String oleApiBaseUrl){
        this.apiClient= apiClient;
        this.oleApiBaseUrl= oleApiBaseUrl;
    }
    public com.jlg.orchestration.dto.inbound.pricing.PricingResponse getPrice(PricingRequest request, String customerNumber) {

        var oleRequest = REQUEST_MAPPER.toOleRequest(request, customerNumber);

        com.jlg.orchestration.dto.outbound.pricing.PricingResponse oleResponse =
                apiClient.post(oleApiBaseUrl, PRICING_API, oleRequest, com.jlg.orchestration.dto.outbound.pricing.PricingResponse.class);
        return RESPONSE_MAPPER.toClientResponse(oleResponse);
    }
}
