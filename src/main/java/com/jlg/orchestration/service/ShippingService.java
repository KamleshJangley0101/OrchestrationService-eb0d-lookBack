package com.jlg.orchestration.service;

import org.mapstruct.factory.Mappers;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import com.jlg.orchestration.client.RestApiClient;
import com.jlg.orchestration.dto.inbound.shippingInfo.ShippingInfoRequest;
import com.jlg.orchestration.dto.outbound.shippingInfo.ShippingInfoResponse;
import com.jlg.orchestration.exception.OutboundApiException;
import com.jlg.orchestration.mapper.shipping.ShippingInfoRequestMapper;
import com.jlg.orchestration.mapper.shipping.ShippingInfoResponseMapper;

/**
 * Orchestrates shipping-info lookups by translating the client request into the
 * OLE API format, invoking the downstream service, and mapping the response back.
 */
@Service
public class ShippingService {

	private static final String SHIPPING_INFO_API = "shipping-info";
	private static final ShippingInfoRequestMapper SHIPPING_REQUEST_MAPPER = Mappers.getMapper(ShippingInfoRequestMapper.class);
	private static final ShippingInfoResponseMapper SHIPPING_RESPONSE_MAPPER = Mappers.getMapper(ShippingInfoResponseMapper.class);

	private final RestApiClient apiClient;
	private final String oleApisBaseUrl;

	/**
	 * @param apiClient      HTTP client used to invoke downstream OLE REST endpoints
	 * @param oleApisBaseUrl base URL for all OLE API calls (bound from {@code ole-apis.base-url})
	 */
	public ShippingService(RestApiClient apiClient, @Value("${ole-apis.base-url}") String oleApisBaseUrl) {
		this.apiClient = apiClient;
		this.oleApisBaseUrl = oleApisBaseUrl;
	}

	/**
	 * Fetches shipping information from the OLE back end for the given request.
	 *
	 * @param request        client-facing request with cart and ship-to details
	 * @param customerNumber value of the inbound {@code X-Customer-Number} header, forwarded
	 *                       to OLE in the outbound request body
	 * @return shipping options and freight eligibility for the requested shipment
	 * @throws OutboundApiException if the downstream call fails
	 */
	public com.jlg.orchestration.dto.inbound.shippingInfo.ShippingInfoResponse getShippingInfo(ShippingInfoRequest request,
			String customerNumber) {
		ShippingInfoResponse oleResponse =
				apiClient.post(oleApisBaseUrl, SHIPPING_INFO_API, SHIPPING_REQUEST_MAPPER.toOleRequest(request, customerNumber),
						ShippingInfoResponse.class);
		if (oleResponse == null) {
			return new com.jlg.orchestration.dto.inbound.shippingInfo.ShippingInfoResponse(false, null, null, null);
		}
		return SHIPPING_RESPONSE_MAPPER.toClientResponse(oleResponse);
	}
}

