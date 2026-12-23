package com.jlg.orchestration.dto.outbound.shippingInfo;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

import com.fasterxml.jackson.databind.ObjectMapper;

/**
 * Verifies the OLE shipping-info payload deserializes the mandatory freight-quote fields,
 * falling back to the primitive defaults when OLE omits them or sends null.
 */
class ShippingInfoResponseJsonTest {

	private final ObjectMapper objectMapper = new ObjectMapper();

	// Checks that freight-quote values OLE sends are read onto the freight type and shipping option.
	@Test
	void deserialize_freightQuoteFieldsPresent_mapped() throws Exception {
		var json = """
				{
				  "freightTypes": [{
				    "freightQuotePercentage": true,
				    "freightQuoteAmount": 125.75,
				    "shippingOptions": [{ "freightQuotedOrder": true }]
				  }]
				}""";

		var freightType = objectMapper.readValue(json, ShippingInfoResponse.class).freightTypes().get(0);

		assertThat(freightType.freightQuotePercentage()).isTrue();
		assertThat(freightType.freightQuoteAmount()).isEqualTo(125.75);
		assertThat(freightType.shippingOptions().get(0).freightQuotedOrder()).isTrue();
	}

	// Checks that freight-quote fields OLE doesn't send default to false / 0.0.
	@Test
	void deserialize_freightQuoteFieldsMissing_defaultToPrimitiveDefaults() throws Exception {
		var json = """
				{
				  "freightTypes": [{
				    "shippingOptions": [{}]
				  }]
				}""";

		var freightType = objectMapper.readValue(json, ShippingInfoResponse.class).freightTypes().get(0);

		assertThat(freightType.freightQuotePercentage()).isFalse();
		assertThat(freightType.freightQuoteAmount()).isEqualTo(0.0);
		assertThat(freightType.shippingOptions().get(0).freightQuotedOrder()).isFalse();
	}

	// Checks that freight-quote fields OLE sends as null default to false / 0.0.
	@Test
	void deserialize_freightQuoteFieldsNull_defaultToPrimitiveDefaults() throws Exception {
		var json = """
				{
				  "freightTypes": [{
				    "freightQuotePercentage": null,
				    "freightQuoteAmount": null,
				    "shippingOptions": [{ "freightQuotedOrder": null }]
				  }]
				}""";

		var freightType = objectMapper.readValue(json, ShippingInfoResponse.class).freightTypes().get(0);

		assertThat(freightType.freightQuotePercentage()).isFalse();
		assertThat(freightType.freightQuoteAmount()).isEqualTo(0.0);
		assertThat(freightType.shippingOptions().get(0).freightQuotedOrder()).isFalse();
	}
}
