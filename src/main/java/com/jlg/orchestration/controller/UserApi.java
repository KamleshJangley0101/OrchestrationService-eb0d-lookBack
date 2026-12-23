package com.jlg.orchestration.controller;

import com.jlg.orchestration.dto.inbound.error.ErrorResponse;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.enums.ParameterIn;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;

@Tag(name = "SCIM", description = "Identity (SCIM) user lifecycle endpoints")
public interface UserApi {

	@Operation(
		summary = "Delete user",
		description = "Deletes the Okta user identified by targetUserLoginId. The target user's customer must belong to "
			+ "the caller's customer hierarchy (X-Customer-Number).",
		parameters = {
			@Parameter(in = ParameterIn.PATH, name = "targetUserLoginId", required = true,
				description = "Login ID (email) of the user to delete", example = "tom@tester.com"),
			@Parameter(in = ParameterIn.HEADER, name = "X-Customer-Number", required = true,
				description = "Caller's customer number", example = "1001001")
		}
	)
	@ApiResponse(responseCode = "204", description = "User deleted")
	@ApiResponse(responseCode = "400", description = "Required X-Customer-Number header is missing",
		content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
	@ApiResponse(responseCode = "403", description = "Caller's customer does not match the target user's customer",
		content = @Content(schema = @Schema(implementation = ErrorResponse.class),
			examples = @ExampleObject(name = "scope-mismatch", value = """
				{
				  "title": "Forbidden",
				  "status": 403,
				  "errorMessage": "Caller is not authorized to delete this user."
				}""")))
	@ApiResponse(responseCode = "404", description = "User not found",
		content = @Content(schema = @Schema(implementation = ErrorResponse.class),
			examples = @ExampleObject(name = "user-not-found", value = """
				{
				  "title": "Not Found",
				  "status": 404,
				  "errorMessage": "The requested user was not found."
				}""")))
	@ApiResponse(responseCode = "502", description = "Downstream UAM service is unavailable",
		content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
	void deleteUser(String targetUserLoginId, String customerNumber);
}

