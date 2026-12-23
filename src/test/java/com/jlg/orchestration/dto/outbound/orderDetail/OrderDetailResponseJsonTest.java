package com.jlg.orchestration.dto.outbound.orderDetail;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

/**
 * Verifies the OLE payload deserializes into primitive types, including OLE's quoted numbers and booleans.
 */
class OrderDetailResponseJsonTest {

	// Checks that OLE's quoted numbers and booleans ("846.65", "1", "false") are read as double, int and boolean.
	@Test
	void quotedNumbersAndBooleans_areReadAsPrimitives() {
		var ole = OrderDetailSamples.oleSample();

		assertThat(ole.freightQuote().freightQuotedOrder()).isFalse();
		assertThat(ole.freightQuote().totalQuotedFreightAmount()).isEqualTo(0.0);

		var line = ole.orderDetails().get(0);
		assertThat(line.lineSequenceNumber()).isEqualTo(1);
		assertThat(line.orderQuantity()).isEqualTo(1);
		assertThat(line.unitPrice()).isEqualTo(846.65);
		assertThat(line.totalPrice()).isEqualTo(846.65);
		assertThat(line.taxAmount()).isEqualTo(0.0);
		assertThat(line.taxRate()).isEqualTo(0.0);
	}

	// Checks that fields OLE sends but the DTO doesn't declare (email, *Desc, thumbnailImageUrl, etc.)
	// are skipped instead of failing deserialization.
	@Test
	void unknownFields_areIgnored() {
		var ole = OrderDetailSamples.oleSample();

		assertThat(ole.orderNumber()).isEqualTo("e22619760");
		assertThat(ole.shippingAddress().postalCode()).isEqualTo("77541");
	}

	// Checks that a number field OLE doesn't send (listPrice) defaults to 0.0
	@Test
	void missingPrimitiveFields_defaultToZero() {
		var line = OrderDetailSamples.oleSample().orderDetails().get(0);

		assertThat(line.listPrice()).isEqualTo(0.0);
	}

	// Checks that arrays OLE sends as [] are read as empty lists, not null.
	@Test
	void emptyArrays_stayEmpty() {
		var ole = OrderDetailSamples.oleSample();

		assertThat(ole.shipments()).isEmpty();
	}

	@Test
	void readsOrderCommentsWhenPresent() {
		var ole = OrderDetailSamples.read("{\"orderComments\":\"Deliver to dock 3\"}");

		assertThat(ole.orderComments()).isEqualTo("Deliver to dock 3");
	}
}
