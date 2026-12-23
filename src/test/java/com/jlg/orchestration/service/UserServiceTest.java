package com.jlg.orchestration.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;

import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.server.ResponseStatusException;

import com.jlg.orchestration.client.RestApiClient;
import com.jlg.orchestration.exception.OutboundApiException;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

	private static final String BASE_URL = "http://gateway.example.com";

	@Mock RestApiClient apiClient;

	UserService userService;

	@BeforeEach
	void setUp() {
		userService = new UserService(apiClient, BASE_URL);
	}

	@Test
	void deleteUser_callsUamWithLoginUserIdHeader() {
		userService.deleteUser("tom@tester.com", "1001001");

		verify(apiClient).delete(eq(BASE_URL), eq("user-delete"),
				eq(Map.of("X-Customer-Number", "1001001")), eq("tom@tester.com"));
	}

	@Test
	void deleteUser_uam404_throwsUserNotFound() {
		doThrow(new OutboundApiException("Downstream service returned 404", 404))
				.when(apiClient).delete(any(), any(), any(), any());

		ResponseStatusException ex = assertThrows(ResponseStatusException.class,
				() -> userService.deleteUser("x@y.com", "1001001"));

		assertEquals(404, ex.getStatusCode().value());
		assertEquals(UserService.USER_NOT_FOUND, ex.getReason());
	}

	@Test
	void deleteUser_uam403_throwsForbidden() {
		doThrow(new OutboundApiException("Downstream service returned 403", 403))
				.when(apiClient).delete(any(), any(), any(), any());

		ResponseStatusException ex = assertThrows(ResponseStatusException.class,
				() -> userService.deleteUser("x@y.com", "1001001"));

		assertEquals(403, ex.getStatusCode().value());
	}

	@Test
	void deleteUser_otherErrors_propagateUnchanged() {
		var err = new OutboundApiException("Downstream service returned 500", 500);
		doThrow(err).when(apiClient).delete(any(), any(), any(), any());

		assertSame(err, assertThrows(OutboundApiException.class,
				() -> userService.deleteUser("x@y.com", "1001001")));
	}
}

