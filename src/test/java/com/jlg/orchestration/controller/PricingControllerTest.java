package com.jlg.orchestration.controller;

import com.jlg.orchestration.dto.inbound.pricing.PricingRequest;
import com.jlg.orchestration.dto.inbound.pricing.PricingResponse;
import com.jlg.orchestration.exception.GlobalExceptionHandler;
import com.jlg.orchestration.service.PricingService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
public class PricingControllerTest {

    @Mock
    private PricingService pricingService;

    @InjectMocks
    private PricingController pricingController;

    @Mock
    private PricingRequest request;

    @Mock
    private PricingResponse response;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp(){
        mockMvc = MockMvcBuilders.standaloneSetup(pricingController).setControllerAdvice(new GlobalExceptionHandler()).build();
    }

    @Test
    void getPrice_returnsServiceResponse(){
        String customerNumber = "1001001";
        when(pricingService.getPrice(request, customerNumber)).thenReturn(response);

        PricingResponse result = pricingController.getPrice(request, customerNumber);

        assertSame(response, result);
        verify(pricingService).getPrice(request, customerNumber);
    }

    @Test
    void getPrice_itemDetailsJson_reachesService() throws Exception{
        String json = """
                {
                    "salesType": "S10",
                    "itemDetails":[
                        {
                            "itemNumber":"0060023",
                            "quantity": 2
                        }
                    ]
                }
                """;
        mockMvc.perform(post("/api/v1/pricing/price").contentType(MediaType.APPLICATION_JSON).header("X-Customer-Number", "1001001").content(json)).andExpect(status().isOk());

        ArgumentCaptor<PricingRequest> captor = ArgumentCaptor.forClass(PricingRequest.class);
        verify(pricingService).getPrice(captor.capture(),eq("1001001"));

        PricingRequest received = captor.getValue();
        assertEquals(1,received.itemDetails().size());
        assertEquals("0060023",received.itemDetails().get(0).itemNumber());
        assertEquals(2,received.itemDetails().get(0).quantity());
    }

    @Test
    void getPrice_legacyItemsJson_returnsBadRequest() throws Exception{
        String json = """
                {
                    "salesType": "S10",
                    "items":[
                        {
                            "itemNumber":"0060023",
                            "quantity": 2
                        }
                    ]
                }
                """;
        mockMvc.perform(post("/api/v1/pricing/price").contentType(MediaType.APPLICATION_JSON).header("X-Customer-Number", "1001001").content(json)).andExpect(status().isBadRequest());

        verifyNoInteractions(pricingService);
    }
}
