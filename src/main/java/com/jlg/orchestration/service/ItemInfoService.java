package com.jlg.orchestration.service;

import org.mapstruct.factory.Mappers;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import com.jlg.orchestration.client.RestApiClient;
import com.jlg.orchestration.dto.inbound.itemInfo.ItemInfoRequest;
import com.jlg.orchestration.dto.inbound.itemInfo.ItemInfoResponse;
import com.jlg.orchestration.mapper.itemInfo.ItemInfoRequestMapper;
import com.jlg.orchestration.mapper.itemInfo.ItemInfoResponseMapper;

/**
 * Orchestrates item-info lookups: adds the customer number to the client request, calls the
 * ATG {@code /api/v1/products/itemInfo} endpoint, and returns the response unchanged.
 */
@Service
public class ItemInfoService {

        private static final String ITEM_INFO_API = "item-info";
        private static final ItemInfoRequestMapper REQUEST_MAPPER = Mappers.getMapper(ItemInfoRequestMapper.class);
        private static final ItemInfoResponseMapper RESPONSE_MAPPER = Mappers.getMapper(ItemInfoResponseMapper.class);

        private final RestApiClient apiClient;
        private final String oleApisBaseUrl;

        /**
         * @param apiClient      HTTP client used to invoke downstream REST endpoints
         * @param oleApisBaseUrl base URL for downstream API calls (bound from {@code ole-apis.base-url})
         */
        public ItemInfoService(RestApiClient apiClient, @Value("${ole-apis.base-url}") String oleApisBaseUrl) {
                this.apiClient = apiClient;
                this.oleApisBaseUrl = oleApisBaseUrl;
        }

        /**
         * @param request        client request (ATG shape without {@code customerNumber})
         * @param customerNumber value of the inbound {@code X-Customer-Number} header
         * @return the ATG item-info response
         * @throws com.jlg.orchestration.exception.OutboundApiException if the downstream call fails
         */
        public ItemInfoResponse getItemInfo(ItemInfoRequest request, String customerNumber) {
                com.jlg.orchestration.dto.outbound.itemInfo.ItemInfoResponse atgResponse =
                                apiClient.post(oleApisBaseUrl, ITEM_INFO_API,
                                                REQUEST_MAPPER.toAtgRequest(request, customerNumber),
                                                com.jlg.orchestration.dto.outbound.itemInfo.ItemInfoResponse.class);
                return RESPONSE_MAPPER.toClientResponse(atgResponse);
        }
}

