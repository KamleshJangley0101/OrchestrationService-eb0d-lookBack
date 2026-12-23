package com.jlg.orchestration.service;

import java.util.List;
import com.jlg.orchestration.dto.inbound.pricing.PricingRequest;
import com.jlg.orchestration.client.RestApiClient;
import com.jlg.orchestration.dto.outbound.pricing.PricingResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.verify;
import static org.mockito.ArgumentMatchers.eq;

import org.mockito.ArgumentCaptor;


import java.math.BigDecimal;

@ExtendWith(MockitoExtension.class)
public class PricingServiceTest {

    @Test
    void getPrice_sendMappingRequestToOle(){
        PricingRequest request = new PricingRequest(
                "S10", List.of(new PricingRequest.Item("0060023",2))
        );
        var oleResponse = new com.jlg.orchestration.dto.outbound.pricing.PricingResponse(
                List.of(new com.jlg.orchestration.dto.outbound.pricing.PricingResponse.ItemDetail(
                        new BigDecimal("846.65"),
                        "0060023",
                        new BigDecimal("1693.30"),
                        new BigDecimal("846.65"),
                        false,
                        new BigDecimal("1343.89")

                ))
        );
        doReturn(oleResponse).when(apiClient).post(any(), any(), any(),any());

        var result = pricingService.getPrice(request, "1001001");
        assertNotNull(result);

        assertEquals(1, result.itemDetails().size());
        assertEquals("0060023", result.itemDetails().get(0).itemNumber());
        assertFalse(result.itemDetails().get(0).netItem());
        assertEquals(new BigDecimal("1343.89"), result.itemDetails().get(0).listPrice());
        assertEquals(new BigDecimal("846.65"), result.itemDetails().get(0).unitPrice());
        assertEquals(new BigDecimal("1693.30"), result.itemDetails().get(0).totalPrice());

        ArgumentCaptor<com.jlg.orchestration.dto.outbound.pricing.PricingRequest> captor =
                ArgumentCaptor.forClass(
                        com.jlg.orchestration.dto.outbound.pricing.PricingRequest.class);

        verify(apiClient).post(
                eq("http://ole-apis.example.com"),
                eq("pricing"),
                captor.capture(),
                eq(PricingResponse.class));

        var sentRequest = captor.getValue();
        assertEquals("1001001", sentRequest.customerNumber());
        assertEquals("S10", sentRequest.salesType());
        assertEquals("0060023", sentRequest.itemDetails().get(0).itemNumber());
        assertEquals(2,sentRequest.itemDetails().get(0).quantity());
    }

    @Test
    void responseMapper_mapsTrueNetItem(){
        var oleItem = new com.jlg.orchestration.dto.outbound.pricing.PricingResponse.ItemDetail(
                        new BigDecimal("846.65"),
                        "0060023",
                        new BigDecimal("1693.30"),
                        new BigDecimal("846.65"),
                        true,
                        new BigDecimal("1343.89"));

                var mapper = org.mapstruct.factory.Mappers.getMapper(
                        com.jlg.orchestration.mapper.pricing.PricingResponseMapper.class);

                var result = mapper.toClientItem(oleItem);
                assertTrue(result.netItem());


    }

    @Mock
    RestApiClient apiClient;

    PricingService pricingService;

    @BeforeEach
    void setUp(){
        pricingService = new PricingService(apiClient, "http://ole-apis.example.com");
    }
}
