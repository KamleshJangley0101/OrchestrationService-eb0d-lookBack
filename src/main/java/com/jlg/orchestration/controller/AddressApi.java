package com.jlg.orchestration.controller;

import com.jlg.orchestration.dto.inbound.addresses.AddressSearchRequest;
import com.jlg.orchestration.dto.inbound.addresses.AddressSearchResponse;
import com.jlg.orchestration.dto.inbound.error.ErrorResponse;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;

@Tag(name = "Addresses", description = "Address-related endpoints for searching customer addresses")
public interface AddressApi {

	@Operation(
		summary = "Search addresses",
		description = "Returns a paginated, searchable, sortable list of addresses for the current customer.",
		requestBody = @io.swagger.v3.oas.annotations.parameters.RequestBody(
			required = true,
			content = @Content(
				mediaType = "application/json",
				schema = @Schema(implementation = AddressSearchRequest.class),
				examples = @ExampleObject(
					name = "secondary-addresses-page",
					summary = "Second page of secondary addresses sorted by customer name",
					value = """
						{
						  "limit": 10,
						  "offset": 1,
						  "searchTerm": "",
						  "sortBy": "customerName",
						  "sortDir": "desc"
						}"""
				)
			)
		)
	)
	@ApiResponse(responseCode = "200", description = "Addresses returned successfully",
		content = @Content(
			schema = @Schema(implementation = AddressSearchResponse.class),
			examples = @ExampleObject(
				name = "single-address-page",
				summary = "A single-item page of results",
				value = """
					{
					  "hasMore": true,
					  "limit": 10,
					  "offset": 1,
					  "startingIndex": 1,
					  "endingIndex": 10,
					  "totalResults": 34530,
					  "items": [
					    {
					      "shipToNumber": "00032658",
					      "companyName": "",
					      "address1": "18251 NAPA ST",
					      "address2": "SUITE 200",
					      "state": "CA",
					      "city": "NORTHRIDGE",
					      "country": "US",
					      "zipCode": "91325",
					      "phoneNumber": "818-555-0100",
					      "contactName": "#379"
					    },
					    {
					      "shipToNumber": "00029744",
					      "companyName": "",
					      "address1": "4949 S HARDING STREET",
					      "state": "IN",
					      "city": "INDY",
					      "country": "US",
					      "zipCode": "46208"
					    }
					  ]
					}"""
			)
		)
	)
	@ApiResponse(responseCode = "404", description = "No addresses match the search criteria",
		content = @Content(
			schema = @Schema(implementation = ErrorResponse.class),
			examples = @ExampleObject(
				name = "no-addresses-found",
				summary = "OLE returned 404 or an empty items list",
				value = """
					{
					  "title": "Not Found",
					  "status": 404,
					  "detail": "There are no addresses matching the criteria",
					  "instance": "/v1/addresses/search"
					}"""
			)
		)
	)
	@ApiResponse(responseCode = "502", description = "Downstream OLE service is unavailable",
		content = @Content(
			schema = @Schema(implementation = ErrorResponse.class),
			examples = @ExampleObject(
				name = "ole-unreachable",
				summary = "OLE service did not respond",
				value = """
					{
					  "title": "Bad Gateway",
					  "status": 502,
					  "errorMessage": "External service invocation failed"
					}"""
			)
		)
	)
	AddressSearchResponse search(AddressSearchRequest request, String customerNumberHeader);
}
