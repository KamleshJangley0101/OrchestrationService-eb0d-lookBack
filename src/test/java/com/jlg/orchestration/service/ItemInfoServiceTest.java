package com.jlg.orchestration.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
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

import com.fasterxml.jackson.databind.ObjectMapper;
import com.jlg.orchestration.client.RestApiClient;
import com.jlg.orchestration.dto.inbound.itemInfo.ItemInfoRequest;
import com.jlg.orchestration.dto.outbound.itemInfo.ItemInfoResponse;
import com.jlg.orchestration.exception.OutboundApiException;

@ExtendWith(MockitoExtension.class)
class ItemInfoServiceTest {

        /** Full ATG sample response (minus requestID, which is dropped). */
        static final String ATG_RESPONSE_JSON = """
                        {
                          "itemDetails": [
                            {
                              "itemNumber": "236259GT",
                              "itemNotFound": false,
                              "consultFactory":{
                              "customerView": true,
                              "approved": true,
                              "customerOrder":true,
                              "approvedDate": "2026-10-15",
                              "comments":[{
                              "commentType": "INFO", "comment": "Approved for ordering"}],
                              "note":{ "noteName": "Factory note", "noteInfo": "Test note"},
                              "attachments": [
                              {
                                  "title": "Test PDF",
                                  "pdfUrl": "/test/item.pdf"
                              }
                              ]
                              },
                              "orderable": true,
                              "isSerialized": false,
                              "specialCharges": [ { "amount": "0.000" } ],
                              "connectionType": [ "DASDA", "FGDFGD" ],
                              "shippable": true,
                              "hazmat": false,
                              "commodityCode": "360",
                              "itemDescription": "GN-PUMP, FUEL",
                              "displayItemNumber": "GN07.0501.0050",
                              "netItem": false,
                              "height": 3.0,
                              "existingItem": true,
                              "alternateItemsExist": "false",
                              "unitOfMeasure": "EA",
                              "newItem": false,
                              "crossRefParts": [ "GN214691", "GN214691GT", "GN236259", "GN236259GT", "07.0501.0050",
                                "07.0501.0050GN", "07.0501.0050GT", "214691", "214691GN", "214691GT", "214691GTGN",
                                "236259", "236259GN", "236259GT", "236259GTGN" ],
                              "weight": "0",
                              "itemLength": 8.5,
                              "returnable": false,
                              "phantomItem": false,
                              "customerItem": true,
                              "warehouseId": "222",
                              "messages": [
                                { "messageId": "W001", "messageDesc": "MSG1", "action": "INFO" },
                                { "messageDesc": "MSG2" },
                                { "messageId": "W003", "action": "BLOCK" }
                              ],
                              "valueClass": "A",
                              "longDescription": "PMP,FUEL SPLY W/BLADE TERMINAL",
                              "phantomItems": [ { "quantity": 4, "description": "SCR CAP HH 5,.250-20X.500", "componentItemNumber": "0641404" } ],
                              "specialPackaging": "P",
                              "consultFactoryItem": false,
                              "freightType": "P",
                              "feature": [ "ASDASD", "FGDFGDFG" ],
                              "includedComponent": [ "FDGDFD", "SKY" ],
                              "quoteWeight": 1.7,
                              "calloutText": "",
                              "noChargeItem": false,
                              "directShipItem": false,
                              "competitiveItem": true,
                              "serialNumRequired": false,
                              "passThruPart": "false",
                              "orderTypeRequired": "16",
                              "discontinuedItem": false,
                              "supersedeItem": true,
                              "supersedeItemNumber": "70008422",
                              "item289": false,
                              "coreReturnAmount": "0.000",
                              "supersedeItemUrl": "/parts/p/70008422",
                              "erpEnvironment": "AA",
                              "itemActive": true,
                              "rebuiltItem": false,
                              "material": [ "LLL", "PPP" ],
                              "itemClass": "COMM",
                              "width": 3.0,
                              "salesLiterature": false
                            }
                          ],
                          "customerNumber": "1200201"
                        }""";

        private static final String BASE_URL = "http://ole-apis.example.com";
        private static final ItemInfoRequest CLIENT_REQUEST = new ItemInfoRequest(
                        List.of(new ItemInfoRequest.Item("236259GT")));

        @Mock RestApiClient apiClient;
        ItemInfoService service;
        final ObjectMapper objectMapper = new ObjectMapper();

        @BeforeEach
        void setUp() {
                service = new ItemInfoService(apiClient, BASE_URL);
        }

        private ItemInfoResponse atgResponse() throws Exception {
                return atgResponse(ATG_RESPONSE_JSON);
        }

        private ItemInfoResponse atgResponse(String json) throws Exception {
                return objectMapper.readValue(json, ItemInfoResponse.class);
        }

        // The ATG request is the client request plus customerNumber from the header.
        @Test
        void getItemInfo_sendsClientFieldsPlusCustomerNumberToAtg() throws Exception {
                doReturn(atgResponse()).when(apiClient).post(any(), any(), any(), any());
                var captor = ArgumentCaptor.forClass(com.jlg.orchestration.dto.outbound.itemInfo.ItemInfoRequest.class);

                service.getItemInfo(CLIENT_REQUEST, "1200201");

                verify(apiClient).post(any(), any(), captor.capture(), any());
                assertEquals(new com.jlg.orchestration.dto.outbound.itemInfo.ItemInfoRequest("1200201",
                                List.of(new com.jlg.orchestration.dto.outbound.itemInfo.ItemInfoRequest.Item("236259GT"))),
                                captor.getValue());
        }

        // The ATG request JSON matches ATG's sample request exactly.
        @Test
        void getItemInfo_atgRequestJsonMatchesAtgContract() throws Exception {
                doReturn(atgResponse()).when(apiClient).post(any(), any(), any(), any());
                var captor = ArgumentCaptor.forClass(com.jlg.orchestration.dto.outbound.itemInfo.ItemInfoRequest.class);

                service.getItemInfo(CLIENT_REQUEST, "1200201");

                verify(apiClient).post(any(), any(), captor.capture(), any());
                assertEquals(objectMapper.readTree("""
                                { "customerNumber": "1200201",
                                  "items": [ { "itemNumber": "236259GT" } ] }"""),
                                objectMapper.valueToTree(captor.getValue()));
        }

        @Test
        void getItemInfo_callsItemInfoServiceConfig() throws Exception {
                doReturn(atgResponse()).when(apiClient).post(any(), any(), any(), any());

                service.getItemInfo(CLIENT_REQUEST, "1200201");

                verify(apiClient).post(eq(BASE_URL), eq("item-info"), any(), eq(ItemInfoResponse.class));
        }

        // Verify APIM field names and types while preserving downstream values
        @Test
        void getItemInfo_clientResponseMatchesApimContract() throws Exception {
                doReturn(atgResponse()).when(apiClient).post(any(), any(), any(), any());
                assertEquals(Boolean.FALSE, atgResponse().itemDetails().get(0).itemNotFound());

                var response = service.getItemInfo(CLIENT_REQUEST, "1200201");

                var expected = objectMapper.readTree(ATG_RESPONSE_JSON);
                var item = (com.fasterxml.jackson.databind.node.ObjectNode) expected.path("itemDetails").get(0);

                var consultFactory = (com.fasterxml.jackson.databind.node.ObjectNode) item.path("consultFactory");
                var attachment = (com.fasterxml.jackson.databind.node.ObjectNode) consultFactory.path("attachments").get(0);
                attachment.set("url",attachment.remove("pdfUrl"));

                item.set("serialized",item.remove("isSerialized"));
                item.set("itemHeight", item.remove("height"));
                item.set("itemWidth", item.remove("width"));

                item.put("itemWeight", Double.parseDouble(item.remove("weight").asText()));
                item.put("alternateItemsExist", Boolean.parseBoolean(item.path("alternateItemsExist").asText()));
                item.put("passThruPart", Boolean.parseBoolean(item.path("passThruPart").asText()));
                item.put("coreReturnAmount", new java.math.BigDecimal(item.path("coreReturnAmount").asText()));
                item.put("salesTypeRequired", "S" + item.remove("orderTypeRequired").asText());

                item.remove("specialCharges");
                item.remove("noChargeItem");
                item.remove("shippable");
                item.remove("itemActive");

                assertEquals(expected, objectMapper.valueToTree(response));
        }

        // ATG sends specialCharges, but it is not part of the client response.
        @Test
        void getItemInfo_specialChargesNotInClientResponse() throws Exception {
                doReturn(atgResponse()).when(apiClient).post(any(), any(), any(), any());

                var response = service.getItemInfo(CLIENT_REQUEST, "1200201");

                assertFalse(objectMapper.valueToTree(response).path("itemDetails").get(0).has("specialCharges"));
        }

        // messageId, messageDesc and action are copied from the ATG message onto the client message.
        @Test
        void getItemInfo_messagesMappedWithAllFields() throws Exception {
                doReturn(atgResponse()).when(apiClient).post(any(), any(), any(), any());

                var response = service.getItemInfo(CLIENT_REQUEST, "1200201");

                var message = response.itemDetails().get(0).messages().get(0);
                assertEquals("W001", message.messageId());
                assertEquals("MSG1", message.messageDesc());
                assertEquals("INFO", message.action());
        }

        // An item ATG returns without messages has no messages key in the client JSON.
        @Test
        void getItemInfo_messagesOmittedWhenNotReturnedByOle() throws Exception {
                doReturn(atgResponse("""
                                { "itemDetails": [ { "itemNumber": "236259GT" } ], "customerNumber": "1200201" }"""))
                                .when(apiClient).post(any(), any(), any(), any());

                var response = service.getItemInfo(CLIENT_REQUEST, "1200201");

                assertNull(response.itemDetails().get(0).messages());
                assertFalse(objectMapper.valueToTree(response).path("itemDetails").get(0).has("messages"));
        }

        // Message fields ATG doesn't send are left out of the client JSON rather than sent as null.
        @Test
        void getItemInfo_messageFieldsOmittedWhenNotReturnedByOle() throws Exception {
                doReturn(atgResponse("""
                                { "itemDetails": [ { "itemNumber": "236259GT", "messages": [ { "messageDesc": "MSG2" } ] } ],
                                  "customerNumber": "1200201" }"""))
                                .when(apiClient).post(any(), any(), any(), any());

                var response = service.getItemInfo(CLIENT_REQUEST, "1200201");

                var message = objectMapper.valueToTree(response).path("itemDetails").get(0).path("messages").get(0);
                assertEquals("MSG2", message.path("messageDesc").asText());
                assertFalse(message.has("messageId"));
                assertFalse(message.has("action"));
        }

        @Test
        void getItemInfo_propagatesOutboundApiException() {
                doThrow(new OutboundApiException("upstream error", 503)).when(apiClient).post(any(), any(), any(), any());

                assertThrows(OutboundApiException.class, () -> service.getItemInfo(CLIENT_REQUEST, "1200201"));
        }
}

