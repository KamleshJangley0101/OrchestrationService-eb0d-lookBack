package com.jlg.orchestration.service;

import java.util.Map;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import com.jlg.orchestration.client.RestApiClient;
import com.jlg.orchestration.exception.OutboundApiException;

/**
 * Orchestrates identity (user lifecycle) operations against the UAM service.
 */
@Service
public class UserService {

	private static final String USER_DELETE_API = "user-delete";
	static final String CUSTOMER_NUMBER_HEADER = "X-Customer-Number";
	static final String USER_NOT_FOUND = "The requested user was not found.";
	static final String CUSTOMER_SCOPE_MISMATCH = "Caller is not authorized to delete this user.";

	private final RestApiClient apiClient;
	private final String gatewayApisBaseUrl;

	/**
	 * @param apiClient          HTTP client used to invoke downstream UAM endpoints
	 * @param gatewayApisBaseUrl base URL for Gateway (UAM) calls (bound from {@code gateway-apis.base-url})
	 */
	public UserService(RestApiClient apiClient, @Value("${gateway-apis.base-url}") String gatewayApisBaseUrl) {
		this.apiClient = apiClient;
		this.gatewayApisBaseUrl = gatewayApisBaseUrl;
	}

	/**
	 * Deletes the target user in Okta via UAM. UAM validates that the target user's customer belongs
	 * to the caller's customer hierarchy.
	 *
	 * @param targetUserLoginId        login ID (email) of the user to delete
	 * @param customerNumber caller's customer number (from the {@code cus} JWT claim via APIM)
	 * @throws ResponseStatusException 404 if the user does not exist, 403 on customer-scope mismatch
	 * @throws OutboundApiException    if the downstream call otherwise fails
	 */
	public void deleteUser(String targetUserLoginId, String customerNumber) {
		try {
			apiClient.delete(gatewayApisBaseUrl, USER_DELETE_API,
					Map.of(CUSTOMER_NUMBER_HEADER, customerNumber), targetUserLoginId);
		} catch (OutboundApiException ex) {
			if (ex.getStatusCode() == HttpStatus.NOT_FOUND.value()) {
				throw new ResponseStatusException(HttpStatus.NOT_FOUND, USER_NOT_FOUND, ex);
			}
			if (ex.getStatusCode() == HttpStatus.FORBIDDEN.value()) {
				throw new ResponseStatusException(HttpStatus.FORBIDDEN, CUSTOMER_SCOPE_MISMATCH, ex);
			}
			throw ex;
		}
	}
}

