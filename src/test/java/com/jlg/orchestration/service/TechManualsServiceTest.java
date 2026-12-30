package com.jlg.orchestration.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.jlg.orchestration.client.RestApiClient;
import com.jlg.orchestration.dto.inbound.techManuals.TechManualsSearchRequest;
import com.jlg.orchestration.dto.outbound.techManuals.TechManualsSearchResponse;
import com.jlg.orchestration.dto.outbound.techManuals.UpdatedTechManualsResponse;
import com.jlg.orchestration.exception.OutboundApiException;

@ExtendWith(MockitoExtension.class)
class TechManualsServiceTest {

    private static final String BASE_URL = "https://gateway.example.com";

    @Mock
    RestApiClient apiClient;

    TechManualsService techManualsService;

    @BeforeEach
    void setUp() {
        techManualsService = new TechManualsService(apiClient, BASE_URL);
    }

    @Test
    void getUpdatedTechManuals_callsDownstreamEndpointAndMapsResponse() {
        var manual = new UpdatedTechManualsResponse.UpdatedTechManual(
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
        var outbound = new UpdatedTechManualsResponse(List.of(manual));

        doReturn(outbound).when(apiClient).get(
                eq(BASE_URL),
                eq("tech-manuals-updated"),
                eq(UpdatedTechManualsResponse.class),
                eq(7));

        var result = techManualsService.getUpdatedTechManuals("CUST-001", "Retail", 7);

        verify(apiClient).get(
                eq(BASE_URL),
                eq("tech-manuals-updated"),
                eq(UpdatedTechManualsResponse.class),
                eq(7));
        assertNotNull(result);
        assertEquals(1, result.data().size());
        assertEquals("31222007", result.data().get(0).publicationNumber());
        assertEquals("https://dam.jlg.com/manual.pdf", result.data().get(0).url());
    }

    @Test
    void getUpdatedTechManuals_nullLookBack_defaultsToThreeDays() {
        var outbound = new UpdatedTechManualsResponse(List.of());
        doReturn(outbound).when(apiClient).get(
                eq(BASE_URL),
                eq("tech-manuals-updated"),
                eq(UpdatedTechManualsResponse.class),
                eq(3));

        var result = techManualsService.getUpdatedTechManuals("CUST-001", "Retail", null);

        verify(apiClient).get(
                eq(BASE_URL),
                eq("tech-manuals-updated"),
                eq(UpdatedTechManualsResponse.class),
                eq(3));
        assertNotNull(result);
        assertEquals(List.of(), result.data());
    }

    @Test
    void getUpdatedTechManuals_nullDownstreamResponse_returnsEmptyData() {
        doReturn(null).when(apiClient).get(
                eq(BASE_URL),
                eq("tech-manuals-updated"),
                eq(UpdatedTechManualsResponse.class),
                eq(3));

        var result = techManualsService.getUpdatedTechManuals("CUST-001", null, 3);

        assertNotNull(result);
        assertEquals(List.of(), result.data());
    }

    @Test
    void getUpdatedTechManuals_downstreamFailure_propagatesException() {
        doThrow(new OutboundApiException("downstream WholeGoods failure", 502))
                .when(apiClient).get(
                        eq(BASE_URL),
                        eq("tech-manuals-updated"),
                        eq(UpdatedTechManualsResponse.class),
                        eq(3));

        assertThrows(OutboundApiException.class,
                () -> techManualsService.getUpdatedTechManuals("CUST-001", "Retail", 3));
    }

    @Test
    void searchUpdatedTechManuals_callsDownstreamAndMapsResponse() {
        TechManualsSearchRequest inboundRequest = new TechManualsSearchRequest(List.of(
                new TechManualsSearchRequest.TechManualMachine(
                        "00000001", "pvccode123", "824", "534C-6")));

        TechManualsSearchResponse outboundResponse = new TechManualsSearchResponse(
                List.of(new TechManualsSearchResponse.TechPublicationMapping(
                        "00000001", "pvccode123", "534C-6", "824", List.of("24604128"))),
                List.of(new TechManualsSearchResponse.TechPublication(
                        "Operation;Service Manual", List.of("Operation", "Service"),
                        "24604128", "2002-07-01", "2026-07-18T06:43:26Z",
                        List.of("*Not Applicable"), List.of("824"), List.of("534C-6"),
                        "534C-6:0388247-0388349", null, null,
                        List.of("JLG"), "A", "English (United States)",
                        "https://dam-t.jlg.com/manual.pdf")));

        doReturn(outboundResponse).when(apiClient).post(
                eq(BASE_URL), eq("tech-manuals-search"), any(), eq(TechManualsSearchResponse.class));

        var result = techManualsService.searchUpdatedTechManuals("CUST-001", "Retail", inboundRequest);

        ArgumentCaptor<com.jlg.orchestration.dto.outbound.techManuals.TechManualsSearchRequest> captor =
                ArgumentCaptor.forClass(com.jlg.orchestration.dto.outbound.techManuals.TechManualsSearchRequest.class);
        verify(apiClient).post(
                eq(BASE_URL), eq("tech-manuals-search"), captor.capture(), eq(TechManualsSearchResponse.class));

        assertEquals(1, captor.getValue().machines().size());
        assertEquals("00000001", captor.getValue().machines().get(0).serialNumber());
        assertEquals("pvccode123", captor.getValue().machines().get(0).pvcCode());
        assertEquals("824", captor.getValue().machines().get(0).productCode());
        assertEquals("534C-6", captor.getValue().machines().get(0).modelNumber());
        assertEquals(1, result.mapping().size());
        assertEquals("24604128", result.mapping().get(0).techPubs().get(0));
        assertEquals(1, result.techPubs().size());
        assertEquals("24604128", result.techPubs().get(0).publicationNumber());
    }

    @Test
    void searchUpdatedTechManuals_nullDownstreamResponse_returnsEmptyLists() {
        TechManualsSearchRequest inboundRequest = new TechManualsSearchRequest(List.of(
                new TechManualsSearchRequest.TechManualMachine(
                        "00000001", "pvccode123", "824", "534C-6")));

        doReturn(null).when(apiClient).post(
                eq(BASE_URL), eq("tech-manuals-search"), any(), eq(TechManualsSearchResponse.class));

        var result = techManualsService.searchUpdatedTechManuals("CUST-001", null, inboundRequest);

        assertNotNull(result);
        assertEquals(List.of(), result.mapping());
        assertEquals(List.of(), result.techPubs());
    }

    @Test
    void searchUpdatedTechManuals_downstreamFailure_propagatesException() {
        TechManualsSearchRequest inboundRequest = new TechManualsSearchRequest(List.of(
                new TechManualsSearchRequest.TechManualMachine(
                        "00000001", "pvccode123", "824", "534C-6")));

        doThrow(new OutboundApiException("downstream WholeGoods failure", 502))
                .when(apiClient).post(
                        eq(BASE_URL), eq("tech-manuals-search"), any(), eq(TechManualsSearchResponse.class));

        assertThrows(OutboundApiException.class,
                () -> techManualsService.searchUpdatedTechManuals("CUST-001", "Retail", inboundRequest));
    }
}
