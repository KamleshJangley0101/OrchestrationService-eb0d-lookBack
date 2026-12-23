package com.jlg.orchestration.controller;

import com.jlg.orchestration.dto.inbound.customerDetails.CustomerDetailsResponse;
import com.jlg.orchestration.exception.GlobalExceptionHandler;
import com.jlg.orchestration.exception.OutboundApiException;
import com.jlg.orchestration.service.CustomerDetailsService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
public class CustomerDetailsControllerTest {

    private static final String URL = "/api/v1/customer-details";
    private static final String CUSTOMER_NUMBER = "1001001";

    @Mock
    CustomerDetailsService customerDetailsService;

    MockMvc mockMvc;

    @BeforeEach
    void setUp(){
        mockMvc = MockMvcBuilders
                .standaloneSetup(
                        new CustomerDetailsController(customerDetailsService)).setControllerAdvice(new GlobalExceptionHandler()).build();
    }

    @Test
    void getCustomerDetails_validRequest_returns200() throws Exception{
        when(customerDetailsService.getCustomerDetails()).thenReturn(new CustomerDetailsResponse(
                CUSTOMER_NUMBER,
                "Sample Customer",
                "traditional",
                "USD",
                true,
                true,
                true,
                true,
                true,
                true,
                false));

        mockMvc.perform(get(URL)
                .header("X-Customer-Number", CUSTOMER_NUMBER)).andExpect(status().isOk())
                .andExpect(jsonPath("$.customerNumber").value(CUSTOMER_NUMBER))
                .andExpect(jsonPath("$.customerName").value("Sample Customer"))
                .andExpect(jsonPath("$.customerType").value("traditional"))
                .andExpect(jsonPath("$.defaultCurrencyCode").value("USD"))
                .andExpect(jsonPath("$.allowStoreId").value(true))
                .andExpect(jsonPath("$.storeIdRequired").value(true))
                .andExpect(jsonPath("$.taxEnabled").value(true))
                .andExpect(jsonPath("$.preventShipToZero").value(true))
                .andExpect(jsonPath("$.allowChangeShipTo").value(true))
                .andExpect(jsonPath("$.allowOrderComments").value(true))
                .andExpect(jsonPath("$.showItemNet").value(false));

        verify(customerDetailsService).getCustomerDetails();
    }

    @Test
    void getCustomerDetails_missingCustomerNumberHeader_return400() throws Exception{
        mockMvc.perform(get(URL))
        .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.errorMessage").value("Required header 'X-Customer-Number' is missing"));

        verify(customerDetailsService, never()).getCustomerDetails();
    }

    @Test
    void getCustomerDetails_customerNotFound_return404() throws Exception{
        when(customerDetailsService.getCustomerDetails()).thenThrow(new OutboundApiException("Customer not found", 404));

        mockMvc.perform(get(URL)
                .header("X-Customer-Number", CUSTOMER_NUMBER))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));

        verify(customerDetailsService).getCustomerDetails();
    }

    @Test
    void getCustomerDetails_downstreamBadRequest_return400() throws Exception{

        when(customerDetailsService.getCustomerDetails()).thenThrow(new OutboundApiException("Bad Request", 400));

        mockMvc.perform(get(URL)
                        .header("X-Customer-Number", CUSTOMER_NUMBER))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));

    }
    @Test
    void getCustomerDetails_downstreamFailure_return500() throws Exception{

        when(customerDetailsService.getCustomerDetails()).thenThrow(new OutboundApiException("Internal Server Error", 500));

        mockMvc.perform(get(URL)
                        .header("X-Customer-Number", CUSTOMER_NUMBER))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.status").value(500));
    }

    @Test
    void getCustomerDetails_serviceUnavailable_return503() throws Exception{

        when(customerDetailsService.getCustomerDetails()).thenThrow(new OutboundApiException("Service Unavailable", 503));

        mockMvc.perform(get(URL)
                        .header("X-Customer-Number", CUSTOMER_NUMBER))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.status").value(503));
    }

    @Test
    void getCustomerDetails_gatewayTimeout_return504() throws Exception{

        when(customerDetailsService.getCustomerDetails()).thenThrow(new OutboundApiException("Gateway Timeout", 504));

        mockMvc.perform(get(URL)
                        .header("X-Customer-Number", CUSTOMER_NUMBER))
                .andExpect(status().isGatewayTimeout())
                .andExpect(jsonPath("$.status").value(504));
    }

    @Test
    void getCustomerDetails_blankCustomerNumber_return400() throws Exception{
        mockMvc.perform(get(URL).header("X-Customer-Number", " ")).andExpect(status().isBadRequest());

        verify(customerDetailsService, never()).getCustomerDetails();
    }




}
