package com.jlg.orchestration.service;

import org.mapstruct.factory.Mappers;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import com.jlg.orchestration.client.RestApiClient;
import com.jlg.orchestration.dto.inbound.customerDetails.CustomerDetailsResponse;
import com.jlg.orchestration.mapper.customerDetails.CustomerDetailsResponseMapper;

@Service
public class CustomerDetailsService {

    private static final String CUSTOMER_DETAILS_API = "customer-details";
    private static final CustomerDetailsResponseMapper RESPONSE_MAPPER = Mappers.getMapper(CustomerDetailsResponseMapper.class);
    private final RestApiClient apiClient;
    private final String oleApisBaseUrl;

    public CustomerDetailsService(
            RestApiClient apiClient, @Value("${ole-apis.base-url}") String oleApisBaseUrl){
        this.apiClient = apiClient;
        this.oleApisBaseUrl = oleApisBaseUrl;
    }

    public CustomerDetailsResponse getCustomerDetails(){
        com.jlg.orchestration.dto.outbound.customerDetails.CustomerDetailsResponse  atgResponse = apiClient.get(oleApisBaseUrl,
                CUSTOMER_DETAILS_API, com.jlg.orchestration.dto.outbound.customerDetails.CustomerDetailsResponse.class);

        return RESPONSE_MAPPER.toClientResponse(atgResponse);
    }
}
