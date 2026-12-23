package com.jlg.orchestration.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import com.jlg.orchestration.dto.inbound.itemInfo.ItemInfoRequest;
import com.jlg.orchestration.dto.inbound.itemInfo.ItemInfoResponse;
import com.jlg.orchestration.exception.GlobalExceptionHandler;
import com.jlg.orchestration.exception.OutboundApiException;
import com.jlg.orchestration.service.ItemInfoService;

@ExtendWith(MockitoExtension.class)
class ItemInfoControllerTest {

        private static final String URL = "/api/v1/products/item-info";
        private static final String BODY = """
                        {
                          "itemDetails": [ { "itemNumber": "236259GT" } ] }""";

        @Mock ItemInfoService itemInfoService;
        MockMvc mockMvc;

        @BeforeEach
        void setUp() {
                mockMvc = MockMvcBuilders.standaloneSetup(new ItemInfoController(itemInfoService))
                                .setControllerAdvice(new GlobalExceptionHandler())
                                .build();
        }

        @Test
        void getItemInfo_validRequest_returns200AndDelegatesWithHeader() throws Exception {
                when(itemInfoService.getItemInfo(any(), any()))
                                .thenReturn(new ItemInfoResponse(List.of(), "1200201"));

                mockMvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON)
                                                .header("X-Customer-Number", "1200201").content(BODY))
                                .andExpect(status().isOk())
                                .andExpect(jsonPath("$.customerNumber").value("1200201"))
                                .andExpect(jsonPath("$.requestID").doesNotExist());

                verify(itemInfoService).getItemInfo(eq(new ItemInfoRequest(
                                List.of(new ItemInfoRequest.Item("236259GT")))), eq("1200201"));
        }

        @Test
        void getItemInfo_missingCustomerNumberHeader_returns400() throws Exception {
                mockMvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON).content(BODY))
                                .andExpect(status().isBadRequest())
                                .andExpect(jsonPath("$.errorMessage").value("Required header 'X-Customer-Number' is missing"));

                verify(itemInfoService, never()).getItemInfo(any(), any());
        }

        @Test
        void getItemInfo_invalidBody_returns400() throws Exception {
                mockMvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON)
                                                .header("X-Customer-Number", "1200201")
                                                .content("{ \"itemDetails\": [ { \"itemNumber\": \"\" } ] }"))
                                .andExpect(status().isBadRequest())
                                .andExpect(jsonPath("$.errorDetails[0].field").value("itemDetails[0].itemNumber"));

                verify(itemInfoService, never()).getItemInfo(any(), any());
        }

        @Test
        void getItemInfo_downstreamFailure_returnsMatchingStatus() throws Exception {
                when(itemInfoService.getItemInfo(any(), any())).thenThrow(new OutboundApiException("not found", 404));

                mockMvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON)
                                                .header("X-Customer-Number", "1200201").content(BODY))
                                .andExpect(status().isNotFound())
                                .andExpect(jsonPath("$.status").value(404));
        }
}

