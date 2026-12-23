package com.jlg.orchestration.exception;

import java.util.ArrayList;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingRequestHeaderException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.NoHandlerFoundException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import com.fasterxml.jackson.core.JsonLocation;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonMappingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.exc.MismatchedInputException;
import com.jlg.orchestration.dto.inbound.error.ErrorResponse;
import com.jlg.orchestration.dto.inbound.error.FieldValidationError;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolationException;

@RestControllerAdvice
public class GlobalExceptionHandler {

	private static final Logger logger = LoggerFactory.getLogger(GlobalExceptionHandler.class);

	static final String DEFAULT_OUTBOUND_MESSAGE = "External service invocation failed";
	private static final List<String> DOWNSTREAM_MESSAGE_FIELDS =
			List.of("errorMessage", "errorDescription", "message", "detail", "title", "error");
	private static final ObjectMapper JSON = new ObjectMapper();

	@ExceptionHandler(MethodArgumentNotValidException.class)
	public ResponseEntity<ErrorResponse> handleValidation(MethodArgumentNotValidException ex, HttpServletRequest request) {
		List<FieldValidationError> fieldErrors = ex.getBindingResult().getFieldErrors().stream()
				.map(fe -> new FieldValidationError(fe.getField(), fe.getDefaultMessage()))
				.toList();
		return validationResponse(fieldErrors);
	}

	@ExceptionHandler(HandlerMethodValidationException.class)
	public ResponseEntity<ErrorResponse> handleMethodValidation(HandlerMethodValidationException ex, HttpServletRequest request) {
		List<FieldValidationError> fieldErrors = ex.getAllValidationResults().stream()
				.flatMap(r -> r.getResolvableErrors().stream()
						.map(err -> new FieldValidationError(
								r.getMethodParameter().getParameterName(), err.getDefaultMessage())))
				.toList();
		return validationResponse(fieldErrors);
	}

	@ExceptionHandler(ConstraintViolationException.class)
	public ResponseEntity<ErrorResponse> handleConstraintViolation(ConstraintViolationException ex, HttpServletRequest request) {
		List<FieldValidationError> fieldErrors = ex.getConstraintViolations().stream()
				.map(v -> new FieldValidationError(stripMethodName(v.getPropertyPath().toString()), v.getMessage()))
				.toList();
		return validationResponse(fieldErrors);
	}

	@ExceptionHandler(ResponseStatusException.class)
	public ResponseEntity<ErrorResponse> handleResponseStatus(ResponseStatusException ex, HttpServletRequest request) {
		int status = ex.getStatusCode().value();
		return ResponseEntity.status(status).body(
				new ErrorResponse(resolveTitle(status), status, ex.getReason(), null));
	}

	/**
	 * Wraps downstream failures in the standard {@link ErrorResponse}. When the downstream body is JSON
	 * and carries a message field, that message is surfaced; otherwise a fixed message is returned.
	 */
	@ExceptionHandler(OutboundApiException.class)
	public ResponseEntity<ErrorResponse> handleRestInvocation(OutboundApiException ex, HttpServletRequest request) {
		int status = ex.getStatusCode() > 0 ? ex.getStatusCode() : 502;
		logger.warn("Outbound call failed on {} {} with status {}: {}", request.getMethod(), request.getRequestURI(),
				status, ex.getResponseBody() != null ? ex.getResponseBody() : ex.getMessage());
		List<FieldValidationError> downstreamErrorDetails = extractDownstreamErrorDetails(ex.getResponseBody());
		String message = extractDownstreamMessage(ex.getResponseBody());
		return ResponseEntity.status(status).body(
				new ErrorResponse(resolveTitle(status), status,
						message != null ? message : DEFAULT_OUTBOUND_MESSAGE,
						downstreamErrorDetails));
	}

	@ExceptionHandler(MissingRequestHeaderException.class)
	public ResponseEntity<ErrorResponse> handleMissingHeader(MissingRequestHeaderException ex, HttpServletRequest request) {
		return ResponseEntity.badRequest().body(
				new ErrorResponse("Bad Request", 400,
						"Required header '" + ex.getHeaderName() + "' is missing", null));
	}

	@ExceptionHandler(MissingServletRequestParameterException.class)
	public ResponseEntity<ErrorResponse> handleMissingParam(MissingServletRequestParameterException ex, HttpServletRequest request) {
		return ResponseEntity.badRequest().body(
				new ErrorResponse("Bad Request", 400,
						"Required parameter '" + ex.getParameterName() + "' is missing", null));
	}

	@ExceptionHandler(MethodArgumentTypeMismatchException.class)
	public ResponseEntity<ErrorResponse> handleTypeMismatch(MethodArgumentTypeMismatchException ex, HttpServletRequest request) {
		String expected = ex.getRequiredType() != null ? describeType(ex.getRequiredType()) : "a valid value";
		return ResponseEntity.badRequest().body(
				new ErrorResponse("Bad Request", 400,
						"Invalid value for parameter '" + ex.getName() + "': expected " + expected, null));
	}

	@ExceptionHandler(HttpMessageNotReadableException.class)
	public ResponseEntity<ErrorResponse> handleUnreadable(HttpMessageNotReadableException ex, HttpServletRequest request) {
		return ResponseEntity.badRequest().body(
				new ErrorResponse("Bad Request", 400, describeUnreadable(ex), null));
	}

	@ExceptionHandler(HttpMediaTypeNotSupportedException.class)
	public ResponseEntity<ErrorResponse> handleUnsupportedMediaType(HttpMediaTypeNotSupportedException ex, HttpServletRequest request) {
		String contentType = ex.getContentType() != null ? ex.getContentType().toString() : "unknown";
		return ResponseEntity.status(415).body(
				new ErrorResponse("Unsupported Media Type", 415,
						"Content type '" + contentType + "' is not supported. Use 'application/json'", null));
	}

	@ExceptionHandler({ NoResourceFoundException.class, NoHandlerFoundException.class })
	public ResponseEntity<ErrorResponse> handleNotFound(Exception ex, HttpServletRequest request) {
		return ResponseEntity.status(HttpStatus.NOT_FOUND).body(
				new ErrorResponse("Not Found", 404, "No endpoint found for this URL", null));
	}

	@ExceptionHandler(HttpRequestMethodNotSupportedException.class)
	public ResponseEntity<ErrorResponse> handleMethodNotAllowed(HttpRequestMethodNotSupportedException ex, HttpServletRequest request) {
		ResponseEntity.BodyBuilder builder = ResponseEntity.status(HttpStatus.METHOD_NOT_ALLOWED);
		if (ex.getSupportedHttpMethods() != null && !ex.getSupportedHttpMethods().isEmpty()) {
			builder.allow(ex.getSupportedHttpMethods().toArray(new org.springframework.http.HttpMethod[0]));
		}
		return builder.body(new ErrorResponse("Method Not Allowed", 405,
				"Request method '" + ex.getMethod() + "' is not supported for this URL", null));
	}

	@ExceptionHandler(Exception.class)
	public ResponseEntity<ErrorResponse> handleGeneric(Exception ex, HttpServletRequest request) {
		logger.error("Unhandled exception on {} {}", request.getMethod(), request.getRequestURI(), ex);
		return ResponseEntity.status(500).body(
				new ErrorResponse("Internal Server Error", 500, "An unexpected error occurred", null));
	}

	// ---- helpers ----

	private static ResponseEntity<ErrorResponse> validationResponse(List<FieldValidationError> fieldErrors) {
		int count = fieldErrors.size();
		String detail = "The request contains " + count + " invalid field" + (count != 1 ? "s" : "") + ".";
		return ResponseEntity.badRequest().body(new ErrorResponse("Bad Request", 400, detail, fieldErrors));
	}

	/** "methodName.arg.field" -> "arg.field" */
	private static String stripMethodName(String path) {
		int idx = path.indexOf('.');
		return idx >= 0 ? path.substring(idx + 1) : path;
	}

	/**
	 * Pulls a human-readable message out of a downstream JSON error body, checking common field names.
	 * Returns null when the body is absent, not JSON, or has no non-blank message field.
	 */
	static String extractDownstreamMessage(String body) {
		if (body == null || body.isBlank()) return null;
		try {
			JsonNode node = JSON.readTree(body);
			if (node == null || !node.isObject()) return null;
			for (String field : DOWNSTREAM_MESSAGE_FIELDS) {
				JsonNode value = node.get(field);
				if (value != null && value.isTextual() && !value.asText().isBlank()) {
					return value.asText();
				}
			}
		} catch (JsonProcessingException ignored) {
			// non-JSON body - fall back to default message
		}
		return null;
	}

	/**
	 * Builds a client-safe description of why the body could not be read: the JSON path of the
	 * offending field and the expected type, or the line/column of a JSON syntax error.
	 * Never echoes the raw Jackson message, which can expose internal class names.
	 */
	static String describeUnreadable(HttpMessageNotReadableException ex) {
		Throwable cause = ex.getMostSpecificCause();
		if (cause instanceof MismatchedInputException mie && !mie.getPath().isEmpty()) {
			String field = toJsonPath(mie.getPath());
			Class<?> target = mie.getTargetType();
			return target != null
					? "Invalid value for field '" + field + "': expected " + describeType(target)
					: "Invalid value for field '" + field + "'";
		}
		if (cause instanceof JsonProcessingException jpe && jpe.getLocation() != null) {
			JsonLocation loc = jpe.getLocation();
			return "Malformed JSON at line " + loc.getLineNr() + ", column " + loc.getColumnNr();
		}
		return "Malformed or unreadable request body";
	}

	private static String toJsonPath(List<JsonMappingException.Reference> path) {
		StringBuilder sb = new StringBuilder();
		for (JsonMappingException.Reference ref : path) {
			if (ref.getFieldName() != null) {
				if (sb.length() > 0) sb.append('.');
				sb.append(ref.getFieldName());
			} else if (ref.getIndex() >= 0) {
				sb.append('[').append(ref.getIndex()).append(']');
			}
		}
		return sb.toString();
	}

	private static String describeType(Class<?> type) {
		if (type == Boolean.class || type == boolean.class) return "boolean (true/false, without quotes)";
		if (type == Integer.class || type == int.class || type == Long.class || type == long.class)
			return "whole number (without quotes)";
		if (Number.class.isAssignableFrom(type) || type == double.class) return "number (without quotes)";
		if (type == String.class) return "string";
		if (List.class.isAssignableFrom(type) || type.isArray()) return "array";
		return "object";
	}

	private static String resolveTitle(int status) {
		try {
			return HttpStatus.valueOf(status).getReasonPhrase();
		} catch (IllegalArgumentException e) {
			return "Error";
		}
	}
	
	/** Extracts downstream errorDetails and maps them to the inbound field-validation contract. */
	static List<FieldValidationError> extractDownstreamErrorDetails(String body) {
		if (body == null || body.isBlank()) return null;
		try {
			JsonNode node = JSON.readTree(body);
			if (node == null || !node.isObject()) return null;

			JsonNode details = node.get("errorDetails");
			if (details == null || !details.isArray() || details.isEmpty()) return null;

			List<FieldValidationError> result = new ArrayList<>();
			for (JsonNode detail : details) {
				if (!detail.isObject()) continue;

				String field = textValue(detail.get("errorCode"));
				String message = textValue(detail.get("title"));
				if (field != null || message != null) {
					result.add(new FieldValidationError(field, message));
				}
			}
			return result.isEmpty() ? null : result;
		} catch (JsonProcessingException ignored) {
			return null;
		}
	}

	private static String textValue(JsonNode value) {
		if (value == null || value.isNull() || !value.isTextual()) return null;
		String text = value.asText();
		return text.isBlank() ? null : text;
	}
}

