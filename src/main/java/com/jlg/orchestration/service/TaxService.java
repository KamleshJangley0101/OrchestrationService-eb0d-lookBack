package com.jlg.orchestration.service;

import com.jlg.orchestration.mapper.tax.TaxResponseMapper;
import org.mapstruct.factory.Mappers;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import com.jlg.orchestration.client.RestApiClient;
import com.jlg.orchestration.dto.inbound.tax.TaxRequest;
import com.jlg.orchestration.mapper.tax.TaxRequestMapper;
import org.springframework.web.server.ResponseStatusException;

import java.util.HashSet;
import java.util.Set;


@Service
public class TaxService {
    private static final String TAX_API = "tax";
    private static final TaxRequestMapper REQUEST_MAPPER = Mappers.getMapper(TaxRequestMapper.class);
    private final RestApiClient apiClient;
    private final String oleApiBaseUrl;

    public TaxService(RestApiClient apiClient, @Value("${ole-apis.base-url}") String oleApiBaseUrl)
    {
        this.apiClient = apiClient;
        this.oleApiBaseUrl = oleApiBaseUrl;
    }

    public com.jlg.orchestration.dto.inbound.tax.TaxResponse calculateTax(TaxRequest request, String customerNumber) {
        Set<Integer> lineNumber = new HashSet<>();
        for(TaxRequest.Item item: request.itemDetails()){
            if(!lineNumber.add(item.sequenceNumber())){ throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Duplicate sequenceNumber:" + item.sequenceNumber());
            }
        }
        var atgRequest = REQUEST_MAPPER.toAtgRequest(request, customerNumber);

     com.jlg.orchestration.dto.outbound.tax.TaxResponse atgResponse =
             apiClient.post(oleApiBaseUrl, TAX_API, atgRequest, com.jlg.orchestration.dto.outbound.tax.TaxResponse.class);
        return TaxResponseMapper.toClientResponse(atgResponse,request);
    }

}
