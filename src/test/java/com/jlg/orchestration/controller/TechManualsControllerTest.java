package com.jlg.orchestration.controller;

import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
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

import com.jlg.orchestration.dto.inbound.techManuals.UpdatedTechManual;
import com.jlg.orchestration.dto.inbound.techManuals.UpdatedTechManualsResponse;
import com.jlg.orchestration.dto.inbound.techManuals.TechManualsSearchRequest;
import com.jlg.orchestration.dto.inbound.techManuals.TechManualsSearchResponse;
import com.jlg.orchestration.exception.GlobalExceptionHandler;
import com.jlg.orchestration.service.TechManualsService;

@ExtendWith(MockitoExtension.class)
class TechManualsControllerTest {

    private static final String URL = "/api/v1/tech-manuals/updated";
    private static final String SEARCH_URL = "/api/v1/tech-manuals/search";

    @Mock
    TechManualsService techManualsService;

    MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders
                .standaloneSetup(new TechManualsController(techManualsService))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    void getUpdatedTechManuals_validHeaders_returns200WithBodyAndDelegatesTrimmedHeaders() throws Exception {
        UpdatedTechManual manual = new UpdatedTechManual(
                "Kit Instruction Manual",
                List.of("Kit Instruction"),
                "31222007",
                "2026-12-02T21:01:05.6869046Z",
                "2026-12-02T21:01:10.8491770Z",
                false,
                true,
                false,
                "",
                "",
                "",
                List.of("*Not Applicable"),
                List.of(),
                List.of("1075", "2733", "AG925"),
                List.of("JLG"),
                "B",
                "English (United States)",
                "https://dam.jlg.com/manual.pdf");
        UpdatedTechManualsResponse response = new UpdatedTechManualsResponse(List.of(manual));
        when(techManualsService.getUpdatedTechManuals("CUST-001", "Retail", 3)).thenReturn(response);

        mockMvc.perform(get(URL)
                        .header("X-Customer-Number", "  CUST-001  ")
                        .header("X-Customer-Type", "  retail  "))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data").isArray())
                .andExpect(jsonPath("$.data[0].publicationNumber").value("31222007"))
                .andExpect(jsonPath("$.data[0].isUpdated").value(true))
                .andExpect(jsonPath("$.data[0].modelNumber[0]").value("1075"))
                .andExpect(jsonPath("$.data[0].url").value("https://dam.jlg.com/manual.pdf"));

        verify(techManualsService).getUpdatedTechManuals("CUST-001", "Retail", 3);
    }

    @Test
    void getUpdatedTechManuals_traditionalCustomerTypeCaseInsensitive_delegatesCanonicalValue() throws Exception {
        when(techManualsService.getUpdatedTechManuals("CUST-001", "Traditional", 3))
                .thenReturn(new UpdatedTechManualsResponse(List.of()));

        mockMvc.perform(get(URL)
                        .header("X-Customer-Number", "CUST-001")
                        .header("X-Customer-Type", "TRADITIONAL"))
                .andExpect(status().isOk());

        verify(techManualsService).getUpdatedTechManuals("CUST-001", "Traditional", 3);
    }

    @Test
    void getUpdatedTechManuals_invalidCustomerTypeHeader_returns400WithoutCallingService() throws Exception {
        mockMvc.perform(get(URL)
                        .header("X-Customer-Number", "CUST-001")
                        .header("X-Customer-Type", "Wholesale"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.errorMessage")
                        .value("Header 'X-Customer-Type' must be Retail or Traditional"));

        verifyNoInteractions(techManualsService);
    }

    @Test
    void getUpdatedTechManuals_missingCustomerNumberHeader_returns400WithoutCallingService() throws Exception {
        mockMvc.perform(get(URL)
                        .header("X-Customer-Type", "Retail"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.errorMessage").value("Required header 'X-Customer-Number' is missing"));

        verifyNoInteractions(techManualsService);
    }

    @Test
    void getUpdatedTechManuals_blankCustomerNumberHeader_returns400WithoutCallingService() throws Exception {
        mockMvc.perform(get(URL)
                        .header("X-Customer-Number", "   ")
                        .header("X-Customer-Type", "Retail"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.errorMessage").value("Required header 'X-Customer-Number' must not be blank"));

        verifyNoInteractions(techManualsService);
    }

    @Test
    void getUpdatedTechManuals_missingCustomerTypeHeader_returns400WithoutCallingService() throws Exception {
        mockMvc.perform(get(URL)
                        .header("X-Customer-Number", "CUST-001"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.errorMessage").value("Required header 'X-Customer-Type' is missing"));

        verifyNoInteractions(techManualsService);
    }

    @Test
    void getUpdatedTechManuals_blankCustomerTypeHeader_returns400WithoutCallingService() throws Exception {
        mockMvc.perform(get(URL)
                        .header("X-Customer-Number", "CUST-001")
                        .header("X-Customer-Type", "   "))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.errorMessage").value("Required header 'X-Customer-Type' must not be blank"));

        verifyNoInteractions(techManualsService);
    }

    @Test
    void getUpdatedTechManuals_emptyCustomerTypeHeader_returns400WithoutCallingService() throws Exception {
        mockMvc.perform(get(URL)
                        .header("X-Customer-Number", "CUST-001")
                        .header("X-Customer-Type", ""))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.errorMessage").value("Required header 'X-Customer-Type' must not be blank"));

        verifyNoInteractions(techManualsService);
    }


    @Test
    void getUpdatedTechManuals_returnsContentTypeJson() throws Exception {
        when(techManualsService.getUpdatedTechManuals("CUST-001", "Retail", 3))
                .thenReturn(new UpdatedTechManualsResponse(List.of()));

        mockMvc.perform(get(URL)
                        .header("X-Customer-Number", "CUST-001")
                        .header("X-Customer-Type", "Retail"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON));
    }

    @Test
    void getUpdatedTechManuals_validLookBackBoundaries_delegatesToService() throws Exception {
        for (int lookBack : List.of(1, 7, 14)) {
            when(techManualsService.getUpdatedTechManuals("CUST-001", "Retail", lookBack))
                    .thenReturn(new UpdatedTechManualsResponse(List.of()));

            mockMvc.perform(get(URL)
                            .header("X-Customer-Number", "CUST-001")
                            .header("X-Customer-Type", "Retail")
                            .param("lookBack", String.valueOf(lookBack)))
                    .andExpect(status().isOk());

            verify(techManualsService).getUpdatedTechManuals("CUST-001", "Retail", lookBack);
        }
    }

    @Test
    void getUpdatedTechManuals_lookBackOutOfRange_returns400WithoutCallingService() throws Exception {
        for (String invalidLookBack : List.of("0", "-1", "15")) {
            mockMvc.perform(get(URL)
                            .header("X-Customer-Number", "CUST-001")
                            .header("X-Customer-Type", "Retail")
                            .param("lookBack", invalidLookBack))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.status").value(400))
                    .andExpect(jsonPath("$.errorMessage")
                            .value("Query parameter 'lookBack' must be between 1 and 14"));
        }

        verifyNoInteractions(techManualsService);
    }

    @Test
    void getUpdatedTechManuals_nonNumericLookBack_returns400WithoutCallingService() throws Exception {
        mockMvc.perform(get(URL)
                        .header("X-Customer-Number", "CUST-001")
                        .header("X-Customer-Type", "Retail")
                        .param("lookBack", "abc"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));

        verifyNoInteractions(techManualsService);
    }

    @Test
    void searchUpdatedTechManuals_validRequest_returns200AndDelegatesTrimmedHeaders() throws Exception {
        TechManualsSearchResponse response = new TechManualsSearchResponse(
                List.of(new TechManualsSearchResponse.TechPublicationMapping(
                        "00000001", "pvccode123", "534C-6", "824", List.of("24604128"))),
                List.of(new TechManualsSearchResponse.TechPublication(
                        "Operation;Service Manual",
                        List.of("Operation", "Service"),
                        "24604128", "2002-07-01", "2026-07-18T06:43:26Z",
                        List.of("*Not Applicable"), List.of("824"), List.of("534C-6"),
                        "534C-6:0388247-0388349", null, null,
                        List.of("JLG"), "A", "English (United States)",
                        "https://dam-t.jlg.com/manual.pdf")));

        when(techManualsService.searchUpdatedTechManuals(
                eq("CUST-001"), eq("Retail"), org.mockito.ArgumentMatchers.any(TechManualsSearchRequest.class)))
                .thenReturn(response);

        mockMvc.perform(post(SEARCH_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("X-Customer-Number", "  CUST-001  ")
                        .header("X-Customer-Type", "  retail  ")
                        .content("""
                                {
                                  "machines": [{
                                    "serialNumber": "00000001",
                                    "pvcCode": "pvccode123",
                                    "productCode": "824",
                                    "modelNumber": "534C-6"
                                  }]
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.mapping[0].serialNumber").value("00000001"))
                .andExpect(jsonPath("$.mapping[0].techPubs[0]").value("24604128"))
                .andExpect(jsonPath("$.techPubs[0].publicationNumber").value("24604128"))
                .andExpect(jsonPath("$.techPubs[0].url").value("https://dam-t.jlg.com/manual.pdf"));

        verify(techManualsService).searchUpdatedTechManuals(
                eq("CUST-001"), eq("Retail"), org.mockito.ArgumentMatchers.argThat(request ->
                        request.machines().size() == 1
                                && "00000001".equals(request.machines().get(0).serialNumber())
                                && "534C-6".equals(request.machines().get(0).modelNumber())));
    }

    @Test
    void searchUpdatedTechManuals_missingCustomerNumberHeader_returns400WithoutCallingService() throws Exception {
        mockMvc.perform(post(SEARCH_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("X-Customer-Type", "Retail")
                        .content("""
                                {"machines":[{"serialNumber":"SN1","pvcCode":"PVC1","productCode":"824","modelNumber":"534C-6"}]}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.errorMessage").value("Required header 'X-Customer-Number' is missing"));

        verifyNoInteractions(techManualsService);
    }

    @Test
    void searchUpdatedTechManuals_blankCustomerNumberHeader_returns400WithoutCallingService() throws Exception {
        mockMvc.perform(post(SEARCH_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("X-Customer-Number", "   ")
                        .header("X-Customer-Type", "Retail")
                        .content("""
                                {"machines":[{"serialNumber":"SN1","pvcCode":"PVC1","productCode":"824","modelNumber":"534C-6"}]}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.errorMessage")
                        .value("Required header 'X-Customer-Number' must not be blank"));

        verifyNoInteractions(techManualsService);
    }

    @Test
    void searchUpdatedTechManuals_blankMachineField_returns400WithoutCallingService() throws Exception {
        mockMvc.perform(post(SEARCH_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("X-Customer-Number", "CUST-001")
                        .header("X-Customer-Type", "Retail")
                        .content("""
                                {"machines":[{"serialNumber":"   ","pvcCode":"PVC1","productCode":"824","modelNumber":"534C-6"}]}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.errorDetails[0].field").value("machines[0].serialNumber"))
                .andExpect(jsonPath("$.errorDetails[0].message").value("serialNumber must not be blank"));

        verifyNoInteractions(techManualsService);
    }

    @Test
    void searchUpdatedTechManuals_moreThan100Machines_returns400WithoutCallingService() throws Exception {
        StringBuilder machines = new StringBuilder("[");
        for (int i = 0; i < 101; i++) {
            if (i > 0) machines.append(',');
            machines.append("{\"serialNumber\":\"SN").append(i)
                    .append("\",\"pvcCode\":\"PVC\",\"productCode\":\"824\",\"modelNumber\":\"534C-6\"}");
        }
        machines.append(']');

        mockMvc.perform(post(SEARCH_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("X-Customer-Number", "CUST-001")
                        .header("X-Customer-Type", "Retail")
                        .content("{\"machines\":" + machines + "}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.errorDetails[0].message")
                        .value("machines must contain no more than 100 machines"));

        verifyNoInteractions(techManualsService);
    }

    @Test
    void searchUpdatedTechManuals_emptyMachines_returns400WithoutCallingService() throws Exception {
        mockMvc.perform(post(SEARCH_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("X-Customer-Number", "CUST-001")
                        .header("X-Customer-Type", "Retail")
                        .content("{\"machines\":[]}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.errorDetails[0].message").value("machines must not be empty"));

        verifyNoInteractions(techManualsService);
    }

    @Test
    void searchUpdatedTechManuals_missingCustomerTypeHeader_returns400WithoutCallingService() throws Exception {
        mockMvc.perform(post(SEARCH_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("X-Customer-Number", "CUST-001")
                        .content("""
                                {"machines":[{"serialNumber":"SN1","pvcCode":"PVC1","productCode":"824","modelNumber":"534C-6"}]}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.errorMessage").value("Required header 'X-Customer-Type' is missing"));

        verifyNoInteractions(techManualsService);
    }

    @Test
    void searchUpdatedTechManuals_blankCustomerTypeHeader_returns400WithoutCallingService() throws Exception {
        mockMvc.perform(post(SEARCH_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("X-Customer-Number", "CUST-001")
                        .header("X-Customer-Type", "   ")
                        .content("""
                                {"machines":[{"serialNumber":"SN1","pvcCode":"PVC1","productCode":"824","modelNumber":"534C-6"}]}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.errorMessage")
                        .value("Required header 'X-Customer-Type' must not be blank"));

        verifyNoInteractions(techManualsService);
    }

    @Test
    void searchUpdatedTechManuals_emptyCustomerTypeHeader_returns400WithoutCallingService() throws Exception {
        mockMvc.perform(post(SEARCH_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("X-Customer-Number", "CUST-001")
                        .header("X-Customer-Type", "")
                        .content("""
                                {"machines":[{"serialNumber":"SN1","pvcCode":"PVC1","productCode":"824","modelNumber":"534C-6"}]}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.errorMessage")
                        .value("Required header 'X-Customer-Type' must not be blank"));

        verifyNoInteractions(techManualsService);
    }

    @Test
    void searchUpdatedTechManuals_invalidCustomerTypeHeader_returns400WithoutCallingService() throws Exception {
        mockMvc.perform(post(SEARCH_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("X-Customer-Number", "CUST-001")
                        .header("X-Customer-Type", "Wholesale")
                        .content("""
                                {"machines":[{"serialNumber":"SN1","pvcCode":"PVC1","productCode":"824","modelNumber":"534C-6"}]}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.errorMessage")
                        .value("Header 'X-Customer-Type' must be Retail or Traditional"));

        verifyNoInteractions(techManualsService);
    }

    @Test
    void searchUpdatedTechManuals_traditionalCustomerTypeCaseInsensitive_delegatesCanonicalValue() throws Exception {
        when(techManualsService.searchUpdatedTechManuals(
                eq("CUST-001"), eq("Traditional"), org.mockito.ArgumentMatchers.any(TechManualsSearchRequest.class)))
                .thenReturn(new TechManualsSearchResponse(List.of(), List.of()));

        mockMvc.perform(post(SEARCH_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("X-Customer-Number", "CUST-001")
                        .header("X-Customer-Type", "traditional")
                        .content("""
                                {"machines":[{"serialNumber":"SN1","pvcCode":"PVC1","productCode":"824","modelNumber":"534C-6"}]}
                                """))
                .andExpect(status().isOk());

        verify(techManualsService).searchUpdatedTechManuals(
                eq("CUST-001"), eq("Traditional"), org.mockito.ArgumentMatchers.any(TechManualsSearchRequest.class));
    }
}
