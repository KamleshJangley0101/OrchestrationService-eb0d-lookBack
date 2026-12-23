package com.jlg.orchestration.dto.inbound.error;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonInclude;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record ErrorResponse(
		String title,
		int status,
		String errorMessage,
		List<FieldValidationError> errorDetails) {}