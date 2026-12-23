package com.jlg.orchestration.controller;

import com.jlg.orchestration.dto.inbound.tax.TaxRequest;
import com.jlg.orchestration.dto.inbound.tax.TaxResponse;
import com.jlg.orchestration.exception.GlobalExceptionHandler;
import com.jlg.orchestration.service.TaxService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@ExtendWith(MockitoExtension.class)
public class TaxControllerTest {

    @Mock
    private TaxService taxService;

    @InjectMocks
    private TaxController taxController;

    private MockMvc mockMvc;

    @Mock
    private TaxRequest request;

    @Mock
    private TaxResponse response;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(taxController).setControllerAdvice(new GlobalExceptionHandler()).build();
    }

    @Test
    void calculateTax_returnsServiceResponse() {
        String customerNumber = "1001001";

        when(taxService.calculateTax(request, customerNumber)).thenReturn(response);
        TaxResponse result = taxController.calculateTax(request, customerNumber);

        assertSame(response, result);

        verify(taxService).calculateTax(request, customerNumber);
    }

    @Test
    void calculateTax_nullItem_return400() throws Exception {
        String body = """
                {
                "shipToNumber": "12345",
                   "itemDetails": [null],
                   "freightQuote": {
                        "totalQuotedFreightAmount": 0
                    }
                }
                """;
        mockMvc.perform(post("/api/v1/tax/calculate").header("X-Customer-Number", "1001001")
                .contentType(MediaType.APPLICATION_JSON).content(body)).andExpect(status().isBadRequest());

        verify(taxService, never()).calculateTax(any(), any());
    }

    @Test
    void calculateTax_missingCustomerHeader_return400() throws Exception {
        String body = """
                    {
                    "shipToNumber": "12345",
                    "itemDetails": [
                        {
                            "itemNumber": "2716788",
                            "sequenceNumber": 1,
                            "quantity": 2,
                            "totalPrice": 227.70
                        }
                    ],
                    "freightQuote": {
                        "totalQuotedFreightAmount": 25.00
                
                    }
                }
                """;
        mockMvc.perform(post("/api/v1/tax/calculate").contentType(MediaType.APPLICATION_JSON).content(body)).andExpect(status().isBadRequest());
        verify(taxService, never()).calculateTax(any(), any());
    }

    @Test
    void calculateTax_validRequest_returns200() throws Exception {
        String body = """
                                {
                    "shipToNumber": "12345",
                    "itemDetails": [
                        {
                            "itemNumber": "2716788",
                            "sequenceNumber": 1,
                            "quantity": 2,
                            "totalPrice": 227.70
                        }
                    ],
                    "freightQuote": {
                        "totalQuotedFreightAmount": 25.00
                    }
                }
                """;
        TaxRequest expectedRequest = new TaxRequest("12345", List.of(new TaxRequest.Item("2716788", 1, 2, new BigDecimal("227.70"))),
                new TaxRequest.FreightQuote(new BigDecimal("25.00")));

        TaxResponse expectedResponse = new TaxResponse(List.of(new TaxResponse.Item("2716788", 1, new BigDecimal("18.22"),
                new BigDecimal("0.08"), new BigDecimal("1.50"))), new TaxResponse.FreightQuote(new BigDecimal("2.00")));

        when(taxService.calculateTax(eq(expectedRequest), eq("1001001"))).thenReturn(expectedResponse);
        mockMvc.perform(post("/api/v1/tax/calculate").header("X-Customer-Number", "1001001").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk()).andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.itemDetails[0].sequenceNumber").value(1))
                .andExpect(jsonPath("$.itemDetails[0].taxAmount").value(18.22))
                .andExpect(jsonPath("$.itemDetails[0].taxRate").value(0.08))
                .andExpect(jsonPath("$.itemDetails[0].coreReturnTaxAmount").value(1.50))
                .andExpect(jsonPath("$.freightQuote.freightTaxAmount").value(2.00))
                .andExpect(jsonPath("$.itemDetails[0].itemNumber").doesNotExist())
                .andExpect(jsonPath("$.itemDetails[0].lineSequenceNumber").doesNotExist())
                .andExpect(jsonPath("$.itemDetails[0].rate").doesNotExist())
                .andExpect(jsonPath("$.itemDetails[0].coreReturnTax").doesNotExist());

        verify(taxService).calculateTax(eq(expectedRequest), eq("1001001"));

    }

    @Test
    void calculateTax_withoutFreight_returns200() throws Exception {
        String body = """
                                {
                    "shipToNumber": "12345",
                    "itemDetails": [
                        {
                            "itemNumber": "2716788",
                            "sequenceNumber": 1,
                            "quantity": 2,
                            "totalPrice": 227.70
                        }
                        ]
                }
                """;
        TaxRequest expectedRequest = new TaxRequest("12345", List.of(new TaxRequest.Item("2716788", 1, 2, new BigDecimal("227.70"))), null);
        TaxResponse expectedResponse = new TaxResponse(List.of(new TaxResponse.Item("2716788", 1, BigDecimal.ZERO, BigDecimal.ZERO, null)), null);

        when(taxService.calculateTax(eq(expectedRequest), eq("1001001"))).thenReturn(expectedResponse);
        mockMvc.perform(post("/api/v1/tax/calculate").header("X-Customer-Number", "1001001")
                        .contentType(MediaType.APPLICATION_JSON).content(body)).andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.itemDetails[0].sequenceNumber").value(1))
                .andExpect(jsonPath("$.itemDetails[0].taxAmount").value(0))
                .andExpect(jsonPath("$.itemDetails[0].taxRate").value(0))
                .andExpect(jsonPath("$.itemDetails[0].coreReturnTaxAmount").doesNotExist())
                .andExpect(jsonPath("$.itemDetails[0].itemNumber").doesNotExist())
                .andExpect(jsonPath("$.freightQuote").doesNotExist());

        verify(taxService).calculateTax(eq(expectedRequest), eq("1001001"));
    }
    @Test
    void calculateTax_invalidFields_returnsPublicFieldsNames() throws Exception {
        String body = """
                    {
                    "shipToNumber": "12345",
                    "itemDetails": [
                        {
                            "itemNumber": "2716788",
                            "sequenceNumber": 0,
                            "quantity": 0,
                            "totalPrice": 227.70
                        }
                    ]
                }
                """;
        mockMvc.perform(post("/api/v1/tax/calculate").header("X-Customer-Number", "1001001").contentType(MediaType.APPLICATION_JSON).content(body))
                        .andExpect(status().isBadRequest()).andExpect(content().string(org.hamcrest.Matchers.containsString("itemDetails[0].sequenceNumber")))
                        .andExpect(content().string(org.hamcrest.Matchers.containsString("itemDetails[0].quantity")))
                .andExpect(content().string( org.hamcrest.Matchers.not(org.hamcrest.Matchers.containsString("lineSequenceNumber"))))
                .andExpect(content().string(org.hamcrest.Matchers.not(org.hamcrest.Matchers.containsString("orderQty"))));
        verify(taxService, never()).calculateTax(any(), any());

}}