package com.jlg.orchestration.dto.outbound.addresses;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/**
 * OLE API representation of a single address, received as part of the
 * addressesPagination response.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record AddressItem(
	String id,
	String firstName,
	String middleName,
	String lastName,
	String companyName,
	String address1,
	String address2,
	String address3,
	String state,
	String city,
	String country,
	String postalCode,
	String phoneNumber,
	String contactName,
	String contactEmail,
	String shipToNumber) {
}
