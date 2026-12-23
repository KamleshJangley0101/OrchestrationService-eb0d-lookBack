package com.jlg.orchestration.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.jlg.orchestration.client.RestApiClient;
import com.jlg.orchestration.dto.outbound.customerDetails.CustomerDetailsResponse;
import com.jlg.orchestration.exception.OutboundApiException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class CustomerDetailsServiceTest {

    private static final String ATG_RESPONSE_JSON = """
            {
            "customerNumber": "1001001",
                "customerName": "Sample Customer",
                "customerType": "traditional",
                "defaultCurrencyCode": "USD",
                "allowStoreId": true,
                "storeIdRequired": true,
                "taxEnabled": true,
                "preventShipToZero": true,
                "allowChangeShipTo": true,
                "allowOrderComments": true,
                "showItemNet": true
                }
            """;

    private static final String BASE_URL = "http://ole-apis.example.com";
    private static final String SERVICE_NAME = "customer-details";

    @Mock
    RestApiClient apiClient;

    CustomerDetailsService service;

    final ObjectMapper objectMapper = new ObjectMapper();

    @BeforeEach
    void setUp() {
        service = new CustomerDetailsService(apiClient, BASE_URL);
    }

    private CustomerDetailsResponse atgResponse() throws Exception {
        return atgResponse(ATG_RESPONSE_JSON);
    }

    private CustomerDetailsResponse atgResponse(String json) throws Exception {
        return objectMapper.readValue(json, CustomerDetailsResponse.class);
    }

    //Verify the correct downstream service configuration.
    @Test
    void getCustomerDetails_callsCustomerDetailsServiceConfig() throws Exception {
        doReturn(atgResponse()).when(apiClient).get(BASE_URL, SERVICE_NAME, CustomerDetailsResponse.class);

        service.getCustomerDetails();

        verify(apiClient).get(BASE_URL, SERVICE_NAME, CustomerDetailsResponse.class);
    }

    //Verify all response field names, types and values.
    @Test
    void getCustomerDetails_clientResponseMatchesApimContract() throws Exception {
        doReturn(atgResponse()).when(apiClient).get(BASE_URL, SERVICE_NAME, CustomerDetailsResponse.class);

        var response = service.getCustomerDetails();
        var expected = objectMapper.readTree(ATG_RESPONSE_JSON);

        assertEquals(expected, objectMapper.valueToTree(response));
    }

    //Verify all response field names, types and values.
    @Test
    void getCustomerDetails_mapCustomerInformation() throws Exception {
        doReturn(atgResponse()).when(apiClient).get(BASE_URL, SERVICE_NAME, CustomerDetailsResponse.class);

        var response = service.getCustomerDetails();

        assertEquals("1001001", response.customerNumber());
        assertEquals("Sample Customer", response.customerName());
        assertEquals("traditional", response.customerType());
        assertEquals("USD", response.defaultCurrencyCode());

    }

    //Verify boolean configuration flags are preserved.
    @Test
    void getCustomerDetails_mapBooleanFlags() throws Exception {
        doReturn(atgResponse("""
                {
                "customerNumber": "1001001",
                    "customerName": "Sample Customer",
                    "customerType": "retail",
                    "allowStoreId": true,
                    "storeIdRequired": false,
                    "taxEnabled": true,
                    "preventShipToZero": false,
                    "allowChangeShipTo": true,
                    "allowOrderComments": false,
                    "showItemNet": true
                    }
                """)).when(apiClient).get(BASE_URL, SERVICE_NAME, CustomerDetailsResponse.class);

        var response = service.getCustomerDetails();

        assertTrue(response.allowStoreId());
        assertFalse(response.storeIdRequired());
        assertTrue(response.taxEnabled());
        assertFalse(response.preventShipToZero());
        assertTrue(response.allowChangeShipTo());
        assertFalse(response.allowOrderComments());
        assertTrue(response.showItemNet());
    }

    //Verify showItemNet is retained when ATG return false.
    @Test
    void getCustomerDetails_preservesShowItemNetFalse() throws Exception {

        doReturn(atgResponse("""
                {
                "customerNumber": "1001001",
                    "customerName": "Sample Customer",
                    "customerType": "retail",
                    "showItemNet": false
                 }
                """)).when(apiClient).get(BASE_URL, SERVICE_NAME, CustomerDetailsResponse.class);

        var response = service.getCustomerDetails();
        assertEquals(Boolean.FALSE, response.showItemNet());
        var json = objectMapper.valueToTree(response);

        assertTrue(json.has("showItemNet"));
        assertTrue(json.path("showItemNet").isBoolean());
        assertFalse(json.path("showItemNet").booleanValue());
    }

    //Verify missing optional fields are omitted from client JSON.
    @Test
    void getCustomerDetails_optionalFieldsOmittedWhenNotReturnByOle() throws Exception {

        doReturn(atgResponse("""
                {
                "customerNumber": "1001001",
                    "customerName": "Sample Customer",
                    "customerType": "traditional"
                 }
                """)).when(apiClient).get(BASE_URL, SERVICE_NAME, CustomerDetailsResponse.class);

        var response = service.getCustomerDetails();

        assertNull(response.defaultCurrencyCode());
        assertNull(response.allowStoreId());
        assertNull(response.taxEnabled());

        var json = objectMapper.valueToTree(response);

        assertFalse(json.has("defaultCurrencyCode"));
        assertFalse(json.has("allowStoreId"));
        assertFalse(json.has("taxEnabled"));
    }

    //Verify customer not found exception is propagated.
    @Test
    void getCustomerDetails_customerNotFound_propagates404(){
        var exception = new OutboundApiException("Customer not found", 404);

        doThrow(exception).when(apiClient).get(BASE_URL, SERVICE_NAME, CustomerDetailsResponse.class);

        var actual = assertThrows(OutboundApiException.class, service::getCustomerDetails);

        assertEquals(404, actual.getStatusCode());
        assertSame(exception, actual);
    }

    //Verify downstream error status and payload are preserved
    // at the service layer.
    @Test
    void getCustomerDetails_downstreamFailure_preservesErrorBody(){
        String errorBody = """
                {
                  "title": "Internal Server Error",
                  "status": 500,
                  "errorMessage": "Internal server error",
                  "errorDetails": []
                }
                """;
        var exception = new OutboundApiException("Downstream service returned 500", 500, errorBody, "application/json");

        doThrow(exception).when(apiClient).get(BASE_URL, SERVICE_NAME, CustomerDetailsResponse.class);

        var actual = assertThrows(OutboundApiException.class, service::getCustomerDetails);

        assertEquals(500, actual.getStatusCode());
        assertEquals(errorBody, actual.getResponseBody());
        assertEquals("application/json", actual.getResponseContentType());
        assertSame(exception, actual);
    }

    //Verify downstream service unavailable exception.
    @Test
    void getCustomerDetails_propagateOutboundApiException(){
        doThrow(new OutboundApiException("Upstream error", 503)).when(apiClient).get(BASE_URL, SERVICE_NAME, CustomerDetailsResponse.class);

        var exception = assertThrows(OutboundApiException.class, service::getCustomerDetails);

        assertEquals(503, exception.getStatusCode());
    }

}









