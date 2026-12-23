package com.jlg.orchestration.exception;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.validation.BindingResult;
import org.springframework.validation.FieldError;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.server.ResponseStatusException;

import com.jlg.orchestration.dto.inbound.error.ErrorResponse;

class GlobalExceptionHandlerTest {

	private final GlobalExceptionHandler handler = new GlobalExceptionHandler();
	private final MockHttpServletRequest request = new MockHttpServletRequest("POST", "/test");

	@Test
	void handleRestInvocation_usesExceptionStatusCode() {
		OutboundApiException ex = new OutboundApiException("service unavailable", 503);

		@SuppressWarnings("unchecked")
		ResponseEntity<ErrorResponse> response = (ResponseEntity<ErrorResponse>) handler.handleRestInvocation(ex, request);

		assertEquals(503, response.getStatusCode().value());
		assertBody(response, 503, "External service invocation failed");
	}

	@Test
	void handleRestInvocation_zeroStatusCodeDefaults502() {
		// statusCode == 0 means no HTTP code was captured; default to 502
		OutboundApiException ex = new OutboundApiException("no status");

		@SuppressWarnings("unchecked")
		ResponseEntity<ErrorResponse> response = (ResponseEntity<ErrorResponse>) handler.handleRestInvocation(ex, request);

		assertEquals(502, response.getStatusCode().value());
		assertBody(response, 502, "External service invocation failed");
	}

	@Test
	void handleResponseStatus_returnsExceptionStatusAndReason() {
		ResponseStatusException ex = new ResponseStatusException(HttpStatus.NOT_FOUND, "resource missing");

		ResponseEntity<ErrorResponse> response = handler.handleResponseStatus(ex, request);

		assertEquals(404, response.getStatusCode().value());
		assertBody(response, 404, "resource missing");
	}

	@Test
	void handleGeneric_returns500WithMessage() {
		Exception ex = new RuntimeException("unexpected failure");

		ResponseEntity<ErrorResponse> response = handler.handleGeneric(ex, request);

		assertEquals(500, response.getStatusCode().value());
		assertBody(response, 500, "An unexpected error occurred");
	}

	@Test
	void handleGeneric_responseBodyHasNoErrors() {
		ResponseEntity<ErrorResponse> response = handler.handleGeneric(new Exception("boom"), request);

		ErrorResponse body = response.getBody();
		assertNotNull(body);
		assertNull(body.errorDetails());
	}

	private void assertBody(ResponseEntity<ErrorResponse> response, int expectedStatus, String expectedDetail) {
		ErrorResponse body = response.getBody();
		assertNotNull(body);
		assertEquals(expectedStatus, body.status());
		assertEquals(expectedDetail, body.errorMessage());
		assertNotNull(body.title());
	}

	@Test
	void handleValidation_returns400WithFieldErrors() {
		BindingResult br = mock(BindingResult.class);
		MethodArgumentNotValidException ex = mock(MethodArgumentNotValidException.class);
		when(ex.getBindingResult()).thenReturn(br);
		when(br.getFieldErrors()).thenReturn(List.of(
				new FieldError("order", "email", "must be a valid email"),
				new FieldError("order", "quantity", "must be greater than 0")
		));

		ResponseEntity<ErrorResponse> response = handler.handleValidation(ex, request);

		assertEquals(400, response.getStatusCode().value());
		ErrorResponse body = response.getBody();
		assertNotNull(body);
		assertEquals("Bad Request", body.title());
		assertEquals("The request contains 2 invalid fields.", body.errorMessage());
		assertEquals(2, body.errorDetails().size());
		assertEquals("email", body.errorDetails().get(0).field());
		assertEquals("quantity", body.errorDetails().get(1).field());
	}

	@Test
	void handleValidation_singularDetail_forSingleField() {
		BindingResult br = mock(BindingResult.class);
		MethodArgumentNotValidException ex = mock(MethodArgumentNotValidException.class);
		when(ex.getBindingResult()).thenReturn(br);
		when(br.getFieldErrors()).thenReturn(List.of(
				new FieldError("order", "shipToNumber", "must not be blank")
		));

		ResponseEntity<ErrorResponse> response = handler.handleValidation(ex, request);

		assertEquals("The request contains 1 invalid field.", response.getBody().errorMessage());
	}

	@Test
	void handleUnreadable_returns400WithFixedDetail() {
		HttpMessageNotReadableException ex = mock(HttpMessageNotReadableException.class);

		ResponseEntity<ErrorResponse> response = handler.handleUnreadable(ex, request);

		assertEquals(400, response.getStatusCode().value());
		assertEquals("Bad Request", response.getBody().title());
		assertEquals("Malformed or unreadable request body", response.getBody().errorMessage());
	}

	private static HttpMessageNotReadableException unreadable(String json) {
		try {
			new com.fasterxml.jackson.databind.ObjectMapper().readValue(json,
					com.jlg.orchestration.dto.inbound.orderSubmit.OrderSubmitRequest.class);
		} catch (Exception e) {
			return new HttpMessageNotReadableException("JSON parse error", e,
					new org.springframework.mock.http.MockHttpInputMessage(new byte[0]));
		}
		throw new AssertionError("expected parse failure for " + json);
	}

	@Test
	void handleUnreadable_namesNestedField() {
		var response = handler.handleUnreadable(
				unreadable("{\"freightQuote\":{\"freightQuotedOrder\":{}}}"), request);
		assertEquals("Invalid value for field 'freightQuote.freightQuotedOrder': expected boolean (true/false, without quotes)",
				response.getBody().errorMessage());
	}

	@Test
	void handleUnreadable_namesArrayElementField() {
		var response = handler.handleUnreadable(
				unreadable("{\"itemDetails\":[{\"quantity\":[3]}]}"), request);
		assertEquals("Invalid value for field 'itemDetails[0].quantity': expected whole number (without quotes)",
				response.getBody().errorMessage());
	}

	@Test
	void handleUnreadable_namesListField() {
		var response = handler.handleUnreadable(
				unreadable("{\"itemDetails\":\"none\"}"), request);
		assertEquals("Invalid value for field 'itemDetails': expected array",
				response.getBody().errorMessage());
	}

	@Test
	void handleUnreadable_reportsSyntaxErrorLocation() {
		var response = handler.handleUnreadable(unreadable("{\"email\": }"), request);
		assertEquals("Malformed JSON at line 1, column 11", response.getBody().errorMessage());
	}

	@Test
	void handleNotFound_returns404() {
		var ex = new org.springframework.web.servlet.resource.NoResourceFoundException(
				org.springframework.http.HttpMethod.GET, "api/v1/unknown");

		ResponseEntity<ErrorResponse> response = handler.handleNotFound(ex, request);

		assertEquals(404, response.getStatusCode().value());
		assertEquals("Not Found", response.getBody().title());
		assertEquals("No endpoint found for this URL", response.getBody().errorMessage());
		assertNull(response.getBody().errorDetails());
	}

	@Test
	void handleMethodNotAllowed_returns405WithAllowHeader() {
		var ex = new org.springframework.web.HttpRequestMethodNotSupportedException("GET", List.of("POST"));

		ResponseEntity<ErrorResponse> response = handler.handleMethodNotAllowed(ex, request);

		assertEquals(405, response.getStatusCode().value());
		assertEquals("Method Not Allowed", response.getBody().title());
		assertEquals("Request method 'GET' is not supported for this URL", response.getBody().errorMessage());
		assertEquals(java.util.Set.of(org.springframework.http.HttpMethod.POST), response.getHeaders().getAllow());
	}

	@Test
	void handleUnsupportedMediaType_returns415() {
		HttpMediaTypeNotSupportedException ex = new HttpMediaTypeNotSupportedException("text/plain not supported");

		ResponseEntity<ErrorResponse> response = handler.handleUnsupportedMediaType(ex, request);

		assertEquals(415, response.getStatusCode().value());
		assertEquals("Unsupported Media Type", response.getBody().title());
		assertNotNull(response.getBody().errorMessage());
	}

	// ---- ERPTEAM-12907: downstream "title" field is surfaced as the error message ----

	private ResponseEntity<ErrorResponse> outbound(int status, String body) {
		return handler.handleRestInvocation(
				new OutboundApiException("downstream failed", status, body, "application/json"), request);
	}

	@Test
	void handleRestInvocation_surfacesDownstreamTitle() {
		ResponseEntity<ErrorResponse> response = outbound(400,
				"{\"title\":\"Ship-to number 123 is not valid for this customer\",\"status\":400}");

		assertEquals(400, response.getStatusCode().value());
		assertBody(response, 400, "Ship-to number 123 is not valid for this customer");
		assertEquals("Bad Request", response.getBody().title());
		assertNull(response.getBody().errorDetails());
	}

	@Test
	void handleRestInvocation_detailTakesPrecedenceOverTitle() {
		ResponseEntity<ErrorResponse> response = outbound(422,
				"{\"title\":\"Unprocessable Entity\",\"detail\":\"Item 1234 is discontinued\"}");

		assertBody(response, 422, "Item 1234 is discontinued");
	}

	@Test
	void handleRestInvocation_titleTakesPrecedenceOverError() {
		ResponseEntity<ErrorResponse> response = outbound(500,
				"{\"error\":\"Internal Server Error\",\"title\":\"Order service is temporarily unavailable\"}");

		assertBody(response, 500, "Order service is temporarily unavailable");
	}

	@Test
	void handleRestInvocation_blankTitleFallsBackToError() {
		ResponseEntity<ErrorResponse> response = outbound(502,
				"{\"title\":\"   \",\"error\":\"Gateway failure\"}");

		assertBody(response, 502, "Gateway failure");
	}

	@Test
	void handleRestInvocation_nonTextualTitleIsIgnored() {
		ResponseEntity<ErrorResponse> response = outbound(400, "{\"title\":{\"text\":\"nested\"}}");

		assertBody(response, 400, GlobalExceptionHandler.DEFAULT_OUTBOUND_MESSAGE);
	}

	@Test
	void handleRestInvocation_messageFieldPriorityOrder() {
		assertBody(outbound(400, "{\"error\":\"e\",\"title\":\"t\",\"detail\":\"d\",\"message\":\"m\","
				+ "\"errorDescription\":\"ed\",\"errorMessage\":\"em\"}"), 400, "em");
		assertBody(outbound(400, "{\"error\":\"e\",\"title\":\"t\",\"detail\":\"d\",\"message\":\"m\","
				+ "\"errorDescription\":\"ed\"}"), 400, "ed");
		assertBody(outbound(400, "{\"error\":\"e\",\"title\":\"t\",\"detail\":\"d\",\"message\":\"m\"}"),
				400, "m");
	}

	@Test
	void handleRestInvocation_nonJsonBodyUsesDefaultMessage() {
		assertBody(outbound(503, "<html>Service Unavailable</html>"), 503,
				GlobalExceptionHandler.DEFAULT_OUTBOUND_MESSAGE);
	}

	@Test
	void handleRestInvocation_jsonArrayBodyUsesDefaultMessage() {
		assertBody(outbound(400, "[{\"title\":\"ignored\"}]"), 400, GlobalExceptionHandler.DEFAULT_OUTBOUND_MESSAGE);
	}

	@Test
	void handleRestInvocation_noKnownFieldsUsesDefaultMessage() {
		assertBody(outbound(400, "{\"code\":\"E100\"}"), 400, GlobalExceptionHandler.DEFAULT_OUTBOUND_MESSAGE);
	}

	@Test
	void handleRestInvocation_unknownStatusUsesGenericTitle() {
		ResponseEntity<ErrorResponse> response = outbound(599, "{\"title\":\"custom failure\"}");

		assertEquals(599, response.getStatusCode().value());
		assertEquals("Error", response.getBody().title());
		assertEquals("custom failure", response.getBody().errorMessage());
	}

	@Test
	void extractDownstreamMessage_nullOrBlankBody_returnsNull() {
		assertNull(GlobalExceptionHandler.extractDownstreamMessage(null));
		assertNull(GlobalExceptionHandler.extractDownstreamMessage("  "));
	}

	@Test
	void extractDownstreamMessage_titleOnly_returnsTitle() {
		assertEquals("Not Found", GlobalExceptionHandler.extractDownstreamMessage("{\"title\":\"Not Found\"}"));
	}
	
	// ---- other handlers without coverage ----

	@Test
	void handleMissingHeader_returns400() throws Exception {
		var param = new org.springframework.core.MethodParameter(
				GlobalExceptionHandlerTest.class.getDeclaredMethod("dummy", String.class), 0);
		var ex = new org.springframework.web.bind.MissingRequestHeaderException("X-Customer-Number", param);

		ResponseEntity<ErrorResponse> response = handler.handleMissingHeader(ex, request);

		assertEquals(400, response.getStatusCode().value());
		assertBody(response, 400, "Required header 'X-Customer-Number' is missing");
	}

	@Test
	void handleMissingParam_returns400() {
		var ex = new org.springframework.web.bind.MissingServletRequestParameterException("serialNumber", "String");

		ResponseEntity<ErrorResponse> response = handler.handleMissingParam(ex, request);

		assertEquals(400, response.getStatusCode().value());
		assertBody(response, 400, "Required parameter 'serialNumber' is missing");
	}

	@Test
	void handleTypeMismatch_returns400WithExpectedType() {
		var ex = new org.springframework.web.method.annotation.MethodArgumentTypeMismatchException(
				"abc", Integer.class, "page", null, null);

		ResponseEntity<ErrorResponse> response = handler.handleTypeMismatch(ex, request);

		assertEquals(400, response.getStatusCode().value());
		assertBody(response, 400, "Invalid value for parameter 'page': expected whole number (without quotes)");
	}

	@Test
	void handleConstraintViolation_stripsMethodNameFromPath() {
		@SuppressWarnings("unchecked")
		jakarta.validation.ConstraintViolation<Object> violation = mock(jakarta.validation.ConstraintViolation.class);
		jakarta.validation.Path path = mock(jakarta.validation.Path.class);
		when(path.toString()).thenReturn("getBirthCertificate.serialNumber");
		when(violation.getPropertyPath()).thenReturn(path);
		when(violation.getMessage()).thenReturn("must not be blank");
		var ex = new jakarta.validation.ConstraintViolationException(java.util.Set.of(violation));

		ResponseEntity<ErrorResponse> response = handler.handleConstraintViolation(ex, request);

		assertEquals(400, response.getStatusCode().value());
		assertEquals("The request contains 1 invalid field.", response.getBody().errorMessage());
		assertEquals("serialNumber", response.getBody().errorDetails().get(0).field());
		assertEquals("must not be blank", response.getBody().errorDetails().get(0).message());
	}

	@SuppressWarnings("unused")
	private void dummy(String header) {
		// target for MethodParameter in handleMissingHeader test
	}
	
	@Test
	void handleRestInvocation_mapsDownstreamErrorDetailsToFieldValidationErrors() {
		String body = """
				{
				  "errorDetails": [
				    {
				      "errorCode": "freightQuote.freightQuotedOrder",
				      "title": "The value \\"true\\" for property \\"freightQuote.freightQuotedOrder\\" is not a valid string.",
				      "detail": "Exception(Exception)",
				      "error": "post.500."
				    }
				  ],
				  "title": "Order validation failed.",
				  "status": "400"
				}
				""";

		ResponseEntity<ErrorResponse> response = outbound(400, body);

		assertEquals(400, response.getStatusCode().value());
		assertEquals("Bad Request", response.getBody().title());
		assertEquals("Order validation failed.", response.getBody().errorMessage());
		assertNotNull(response.getBody().errorDetails());
		assertEquals(1, response.getBody().errorDetails().size());
		assertEquals("freightQuote.freightQuotedOrder", response.getBody().errorDetails().get(0).field());
		assertEquals("The value \"true\" for property \"freightQuote.freightQuotedOrder\" is not a valid string.",
				response.getBody().errorDetails().get(0).message());
	}
}
