package com.jlg.orchestration.controller;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class StatusControllerTest {

    private final StatusController statusController = new StatusController();

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(statusController).build();
    }

    @Test
    void gatewayHome_returnsOkStatusBody() {
        ResponseEntity<String> result = statusController.gatewayHome();

        assertEquals(HttpStatus.OK, result.getStatusCode());
        assertEquals("{\"status\": \"OK\"}", result.getBody());
    }

    @Test
    void getStatus_returns200WithJsonBody() throws Exception {
        mockMvc.perform(get("/api/status").accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.status").value("OK"));
    }
}

