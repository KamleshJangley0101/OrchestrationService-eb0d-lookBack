package com.jlg.orchestration.service;

import java.util.List;
import com.jlg.orchestration.client.RestApiClient;
import com.jlg.orchestration.dto.inbound.tax.TaxResponse;
import com.jlg.orchestration.dto.inbound.tax.TaxRequest;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

import org.mockito.ArgumentCaptor;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;

@ExtendWith(MockitoExtension.class)
public class TaxServiceTest {

    @Mock
    private RestApiClient apiClient;

    private TaxService taxService;

    @BeforeEach
    void setUp(){
        taxService = new TaxService(apiClient, "http://ole-apis.example.com");
    }

    @Test
    void calculateTax_sendsMappedRequestAndReturnsMappedResponse()
    {
        TaxRequest request = new TaxRequest("00000001", List.of(new TaxRequest.Item("0060023",1,
                2, new BigDecimal("100.00"))), new TaxRequest.FreightQuote(new BigDecimal("60.00")));

        var atgResponse = new com.jlg.orchestration.dto.outbound.tax.TaxResponse(List.of(new com.jlg.orchestration.dto.outbound.tax.TaxResponse.Item(new BigDecimal("0.08"),
                1, new BigDecimal("135.46"), BigDecimal.ZERO)), new com.jlg.orchestration.dto.outbound.tax.TaxResponse.FreightQuote("4.00"));
        doReturn(atgResponse).when(apiClient).post(any(),any(), any(), any());

        TaxResponse result = taxService.calculateTax(request,"1001001");

        assertNotNull(result);
        assertEquals(1,result.itemDetails().size());
        assertEquals("0060023",result.itemDetails().get(0).itemNumber());
        assertEquals(1,result.itemDetails().get(0).lineSequenceNumber());
        assertEquals(new BigDecimal("135.46"), result.itemDetails().get(0).taxAmount());
        assertEquals(new BigDecimal("0.08"), result.itemDetails().get(0).rate());
        assertEquals(BigDecimal.ZERO, result.itemDetails().get(0).coreReturnTax());
        assertNotNull(result.freightQuote());
        assertEquals(new BigDecimal("4.00"), result.freightQuote().freightTaxAmount());

        ArgumentCaptor<com.jlg.orchestration.dto.outbound.tax.TaxRequest> captor = ArgumentCaptor.forClass(com.jlg.orchestration.dto.outbound.tax.TaxRequest.class);
        verify(apiClient).post(eq("http://ole-apis.example.com"),eq("tax"),captor.capture(), eq(com.jlg.orchestration.dto.outbound.tax.TaxResponse.class));

        var sent = captor.getValue();
        assertEquals("1001001",sent.customerNumber());
        assertEquals("00000001", sent.shipToNumber());
        assertEquals("0060023", sent.listItems().get(0).itemNumber());
        assertEquals(2,sent.listItems().get(0).orderQuantity());
        assertEquals(1,sent.listItems().get(0).lineSequenceNumber());
        assertEquals(new BigDecimal("100.00"),sent.listItems().get(0).totalPrice());
        assertNotNull(sent.freightQuote());
        assertEquals(new BigDecimal("60.00"),sent.freightQuote().totalQuotedFreightAmount());
    }

    @Test
    void calculateTax_rejectsDuplicateLineSequenceBeforeCallingAtg(){
        TaxRequest request = new TaxRequest("00000001", List.of(new TaxRequest.Item("0060023",1,2, new BigDecimal("100.00")),
                new TaxRequest.Item("0060024",1,1, new BigDecimal("50.00"))),
                new TaxRequest.FreightQuote(new BigDecimal("25.00")));

        ResponseStatusException ex = assertThrows(ResponseStatusException.class, ()-> taxService.calculateTax(request, "1001001"));
        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
        verifyNoInteractions(apiClient);}

        @Test
        void calculateTax_withoutFreight_mapsRequestAndResponse(){
            TaxRequest request = new TaxRequest("00000001", List.of(new TaxRequest.Item("0060023",
                    1,2, new BigDecimal("100.00"))),null);
            var atgResponse = new com.jlg.orchestration.dto.outbound.tax.TaxResponse(List.of(new com.jlg.orchestration.dto.outbound.tax.TaxResponse.Item(new BigDecimal("0.08"),
                    1,new BigDecimal("8.00"),BigDecimal.ZERO)),null);
        doReturn(atgResponse).when(apiClient).post(any(), any(), any(), any());

                    TaxResponse result = taxService.calculateTax(request, "1001001");
                       assertNotNull(result);
                       assertEquals(1,result.itemDetails().size());
                       assertEquals(new BigDecimal("8.00"), result.itemDetails().get(0).taxAmount());
                       assertNull(result.freightQuote());

                       ArgumentCaptor<com.jlg.orchestration.dto.outbound.tax.TaxRequest> captor =
                               ArgumentCaptor.forClass(com.jlg.orchestration.dto.outbound.tax.TaxRequest.class);
                       verify(apiClient).post(eq("http://ole-apis.example.com"),eq("tax"),captor.capture(),
                               eq(com.jlg.orchestration.dto.outbound.tax.TaxResponse.class));
                       var sent = captor.getValue();

                       assertNull(sent.freightQuote());
                       assertEquals(1,sent.listItems().size());
                       assertEquals(1,sent.listItems().get(0).lineSequenceNumber());
                       assertEquals(2,sent.listItems().get(0).orderQuantity());


    }
    @Test
    void calculateTax_nullFreightTaxAmount_omitsFreightQuote(){
        TaxRequest request = new TaxRequest("00000001", List.of(new TaxRequest.Item("0060023",
                1,2, new BigDecimal("100.00"))),null);
        var atgResponse = new com.jlg.orchestration.dto.outbound.tax.TaxResponse(List.of(new com.jlg.orchestration.dto.outbound.tax.TaxResponse
                .Item( new BigDecimal("0.08"),1, new BigDecimal("8.00"), BigDecimal.ZERO)),new com.jlg.orchestration.dto.outbound.tax.TaxResponse.FreightQuote(null));

        doReturn(atgResponse).when(apiClient).post(any(), any(), any(), any());

        TaxResponse result = taxService.calculateTax(request, "1001001");
        assertNotNull(result);
        assertEquals(1,result.itemDetails().size());
        assertEquals(new BigDecimal("8.00"), result.itemDetails().get(0).taxAmount());
        assertNull(result.freightQuote());

        ArgumentCaptor<com.jlg.orchestration.dto.outbound.tax.TaxRequest> captor =
                ArgumentCaptor.forClass(com.jlg.orchestration.dto.outbound.tax.TaxRequest.class);
        verify(apiClient).post(eq("http://ole-apis.example.com"),eq("tax"),captor.capture(),
                eq(com.jlg.orchestration.dto.outbound.tax.TaxResponse.class));
        var sent = captor.getValue();

        assertNull(sent.freightQuote());
        assertEquals(1,sent.listItems().size());
        assertEquals(1,sent.listItems().get(0).lineSequenceNumber());
        assertEquals(2,sent.listItems().get(0).orderQuantity());


    }
}

