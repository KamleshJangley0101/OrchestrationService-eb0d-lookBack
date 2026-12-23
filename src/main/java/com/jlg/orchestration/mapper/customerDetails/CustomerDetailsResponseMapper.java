package com.jlg.orchestration.mapper.customerDetails;

import com.jlg.orchestration.dto.outbound.customerDetails.CustomerDetailsResponse;
import org.mapstruct.Mapper;

/**
 * Maps the downstream ATG customer details response
 * to the client-facing APIM contract.
 */
@Mapper
public interface CustomerDetailsResponseMapper {

    com.jlg.orchestration.dto.inbound.customerDetails.CustomerDetailsResponse toClientResponse(CustomerDetailsResponse response);
}
