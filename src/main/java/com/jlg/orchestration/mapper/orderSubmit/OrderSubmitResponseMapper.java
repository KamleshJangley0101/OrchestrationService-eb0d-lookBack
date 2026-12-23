package com.jlg.orchestration.mapper.orderSubmit;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import com.jlg.orchestration.dto.outbound.orderSubmit.OrderSubmitResponse;

/**
 * MapStruct mapper that translates the OLE API {@link OrderSubmitResponse}
 * into the client-facing response format.
 */
@Mapper
public interface OrderSubmitResponseMapper {

	@Mapping(target = "orderId", source = "orderNumber")
	com.jlg.orchestration.dto.inbound.orderSubmit.OrderSubmitResponse toClientResponse(
			OrderSubmitResponse response);
}

