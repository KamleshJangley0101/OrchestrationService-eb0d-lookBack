package com.jlg.orchestration.service;

import org.mapstruct.factory.Mappers;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import com.jlg.orchestration.client.RestApiClient;
import com.jlg.orchestration.dto.inbound.addresses.AddressSearchRequest;
import com.jlg.orchestration.dto.inbound.addresses.AddressSearchResponse;
import com.jlg.orchestration.exception.OutboundApiException;
import com.jlg.orchestration.mapper.addresses.AddressSearchRequestMapper;
import com.jlg.orchestration.mapper.addresses.AddressSearchResponseMapper;

/**
 * Orchestrates address-search lookups by translating the client request into the
 * OLE API format, invoking the downstream service, and mapping the response back.
 */
@Service
public class AddressService {

	private static final String ADDRESSES_PAGINATION_API = "addresses-pagination";
	static final String NO_ADDRESSES_FOUND = "There are no addresses matching the criteria";
	private static final AddressSearchRequestMapper ADDRESS_REQUEST_MAPPER = Mappers.getMapper(AddressSearchRequestMapper.class);
	private static final AddressSearchResponseMapper ADDRESS_RESPONSE_MAPPER = Mappers.getMapper(AddressSearchResponseMapper.class);

	private final RestApiClient apiClient;
	private final String oleApisBaseUrl;

	/**
	 * @param apiClient      HTTP client used to invoke downstream OLE REST endpoints
	 * @param oleApisBaseUrl base URL for all OLE API calls (bound from {@code ole-apis.base-url})
	 */
	public AddressService(RestApiClient apiClient, @Value("${ole-apis.base-url}") String oleApisBaseUrl) {
		this.apiClient = apiClient;
		this.oleApisBaseUrl = oleApisBaseUrl;
	}

	/**
	 * Fetches a paginated address list from the OLE back end for the given search request.
	 *
	 * @param request        client-facing request with search/sort/paging criteria
	 * @param customerNumber value of the inbound {@code X-Customer-Number} header, forwarded
	 *                       to OLE in the outbound request body
	 * @return paginated address list matching the requested criteria
	 * @throws ResponseStatusException 404 if OLE returns 404 or no address items
	 * @throws OutboundApiException     if the downstream call fails for any other reason
	 */
	public AddressSearchResponse searchAddresses(AddressSearchRequest request, String customerNumber) {
		com.jlg.orchestration.dto.outbound.addresses.AddressSearchResponse oleResponse;
		try {
			oleResponse = apiClient.post(oleApisBaseUrl, ADDRESSES_PAGINATION_API,
					ADDRESS_REQUEST_MAPPER.toOleRequest(request, customerNumber),
					com.jlg.orchestration.dto.outbound.addresses.AddressSearchResponse.class);
		} catch (OutboundApiException ex) {
			if (ex.getStatusCode() == HttpStatus.NOT_FOUND.value()) {
				throw new ResponseStatusException(HttpStatus.NOT_FOUND, NO_ADDRESSES_FOUND, ex);
			}
			throw ex;
		}
		if (oleResponse == null || oleResponse.items() == null || oleResponse.items().isEmpty()) {
			throw new ResponseStatusException(HttpStatus.NOT_FOUND, NO_ADDRESSES_FOUND);
		}
		return ADDRESS_RESPONSE_MAPPER.toClientResponse(oleResponse);
	}
}
