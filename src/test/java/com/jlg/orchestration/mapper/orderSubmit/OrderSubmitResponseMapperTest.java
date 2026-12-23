package com.jlg.orchestration.mapper.orderSubmit;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

import com.jlg.orchestration.dto.outbound.orderSubmit.OrderSubmitResponse;

class OrderSubmitResponseMapperTest {

	private final OrderSubmitResponseMapper mapper = Mappers.getMapper(OrderSubmitResponseMapper.class);

	@Test
	void mapsAllFields() {
		var client = mapper.toClientResponse(
				new OrderSubmitResponse("SUBMITTED", "COM-100045", "JLG-70001234", ""));

		assertThat(client.comOrderNumber()).isEqualTo("COM-100045");
		assertThat(client.orderId()).isEqualTo("JLG-70001234");
	}

	@Test
	void mapsFailureResponse() {
		var client = mapper.toClientResponse(
				new OrderSubmitResponse("FAILED", "", "", "Invalid ship-to"));

		assertThat(client.comOrderNumber()).isEmpty();
		assertThat(client.orderId()).isEmpty();
	}

	@Test
	void nullResponseMapsToNull() {
		assertThat(mapper.toClientResponse(null)).isNull();
	}
}

