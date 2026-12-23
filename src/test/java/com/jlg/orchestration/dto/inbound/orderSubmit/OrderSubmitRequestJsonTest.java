package com.jlg.orchestration.dto.inbound.orderSubmit;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.fasterxml.jackson.databind.ObjectMapper;

import jakarta.validation.Validation;
import jakarta.validation.Validator;

/** Checks the client JSON contract: field names and number/boolean types. */
class OrderSubmitRequestJsonTest {

	private static final Validator VALIDATOR = Validation.buildDefaultValidatorFactory().getValidator();

	private final ObjectMapper mapper = new ObjectMapper();

	private OrderSubmitRequest read(String json) throws Exception {
		return mapper.readValue(json, OrderSubmitRequest.class);
	}

	@Test
	void readsNumbersAndBooleans() throws Exception {
		var r = read("""
				{
				  "poNumber": "PO-1",
				  "freightQuote": { "freightTaxAmount": 2.23, "totalQuotedFreightAmount": 13.43, "freightQuotedOrder": true },
				  "itemDetails": [ { "sequenceNumber": 1, "itemNumber": "0060023", "quantity": 2, "warehouseId": "222",
				                     "taxAmount": 12.0, "taxRate": 0.003, "unitPrice": 846.65, "listPrice": 1343.89, "totalPrice": 1693.30, "coreReturnAmount": 50.00, "coreReturnTax": 4.13 } ]
				}""");
		assertThat(r.freightQuote().freightTaxAmount()).isEqualByComparingTo("2.23");
		assertThat(r.freightQuote().freightQuotedOrder()).isTrue();
		var line = r.itemDetails().get(0);
		assertThat(line.sequenceNumber()).isEqualTo(1);
		assertThat(line.quantity()).isEqualTo(2);
		assertThat(line.unitPrice()).isEqualTo(new BigDecimal("846.65"));
		assertThat(line.listPrice()).isEqualTo(new BigDecimal("1343.89"));
		assertThat(line.taxRate()).isEqualTo(new BigDecimal("0.003"));
		assertThat(line.coreReturnAmount()).isEqualTo(new BigDecimal("50.00"));
		assertThat(line.coreReturnTax()).isEqualTo(new BigDecimal("4.13"));
	}

	@Test
	void itemNumberKeepsLeadingZeros() throws Exception {
		var r = read("{\"itemDetails\":[{\"itemNumber\":\"0060023\",\"warehouseId\":\"27S\"}]}");
		assertThat(r.itemDetails().get(0).itemNumber()).isEqualTo("0060023");
		assertThat(r.itemDetails().get(0).warehouseId()).isEqualTo("27S");
	}

	// Legacy clients (e.g. SmartEquip) may still send equipmentSerialNumber; it must be ignored silently.
	@Test
	void ignoresLegacyEquipmentSerialNumber() throws Exception {
		var r = read("{\"itemDetails\":[{\"itemNumber\":\"0060023\",\"equipmentSerialNumber\":\"SN-900\"}]}");
		assertThat(r.itemDetails().get(0).itemNumber()).isEqualTo("0060023");
		assertThat(mapper.valueToTree(r.itemDetails().get(0)).has("equipmentSerialNumber")).isFalse();
	}

	@Test
	void readsCampaignSerialNumbersAsListOfStrings() throws Exception {
		var r = read("{\"itemDetails\":[{\"itemNumber\":\"0060023\",\"campaignSerialNumbers\":[\"A\",\"B\"]}]}");
		assertThat(r.itemDetails().get(0).campaignSerialNumbers()).containsExactly("A", "B");
	}

	@Test
	void campaignSerialNumbersIsOptional() throws Exception {
		var r = read("{\"itemDetails\":[{\"itemNumber\":\"0060023\"}]}");
		assertThat(r.itemDetails().get(0).campaignSerialNumbers()).isNull();
	}

	@Test
	void readsUserActionsAsListOfObjects() throws Exception {
		var r = read("{\"itemDetails\":[{\"itemNumber\":\"0060023\",\"userActions\":"
				+ "[{\"consentType\":\"X\",\"consentStatus\":\"declined\"}]}]}");
		var actions = r.itemDetails().get(0).userActions();
		assertThat(actions).hasSize(1);
		assertThat(actions.get(0).consentType()).isEqualTo("X");
		assertThat(actions.get(0).consentStatus()).isEqualTo("declined");
	}

	@Test
	void userActionsIsOptional() throws Exception {
		var r = read("{\"itemDetails\":[{\"itemNumber\":\"0060023\"}]}");
		assertThat(r.itemDetails().get(0).userActions()).isNull();
	}

	@Test
	void consentStatusAcceptsAllowedValuesAndNull() {
		assertThat(VALIDATOR.validate(new OrderSubmitRequest.UserAction("X", "accepted"))).isEmpty();
		assertThat(VALIDATOR.validate(new OrderSubmitRequest.UserAction("X", "declined"))).isEmpty();
		assertThat(VALIDATOR.validate(new OrderSubmitRequest.UserAction("X", "Accepted"))).isEmpty();
		assertThat(VALIDATOR.validate(new OrderSubmitRequest.UserAction("X", "DECLINED"))).isEmpty();
		assertThat(VALIDATOR.validate(new OrderSubmitRequest.UserAction("X", "aCcEpTeD"))).isEmpty();
		assertThat(VALIDATOR.validate(new OrderSubmitRequest.UserAction("X", null))).isEmpty();
		assertThat(VALIDATOR.validate(new OrderSubmitRequest.UserAction(null, null))).isEmpty();
	}

	@Test
	void consentStatusRejectsOtherValues() {
		for (String status : List.of("pending", "PENDING", "", " accepted", "declined ", "accept")) {
			var violations = VALIDATOR.validate(new OrderSubmitRequest.UserAction("X", status));
			assertThat(violations).as("consentStatus=\"%s\"", status).hasSize(1);
			var v = violations.iterator().next();
			assertThat(v.getPropertyPath().toString()).isEqualTo("consentStatus");
			assertThat(v.getMessage()).isEqualTo("must be one of accepted, declined");
		}
	}

	@Test
	void itemDetailCascadesValidationIntoUserActions() throws Exception {
		var r = read("{\"itemDetails\":[{\"itemNumber\":\"0060023\",\"userActions\":"
				+ "[{\"consentStatus\":\"accepted\"},{\"consentStatus\":\"pending\"}]}]}");
		var violations = VALIDATOR.validate(r.itemDetails().get(0));
		assertThat(violations)
				.filteredOn(v -> v.getPropertyPath().toString().equals("userActions[1].consentStatus"))
				.hasSize(1);
		assertThat(violations)
				.noneMatch(v -> v.getPropertyPath().toString().startsWith("userActions[0]"));
	}

	@Test
	void nullOrEmptyUserActionsPassValidation() throws Exception {
		var none = read("{\"itemDetails\":[{\"itemNumber\":\"0060023\"}]}").itemDetails().get(0);
		var empty = read("{\"itemDetails\":[{\"itemNumber\":\"0060023\",\"userActions\":[]}]}").itemDetails().get(0);
		assertThat(VALIDATOR.validate(none))
				.noneMatch(v -> v.getPropertyPath().toString().startsWith("userActions"));
		assertThat(VALIDATOR.validate(empty))
				.noneMatch(v -> v.getPropertyPath().toString().startsWith("userActions"));
	}

	@Test
	void ignoresThirdPartyBillingSystem() throws Exception {
		assertThat(read("{\"thirdPartyBillingSystem\":\"none\"}")).isNotNull();
		assertThat(read("{\"thirdPartyBillingSystem\":{}}")).isNotNull();
		assertThat(read("{\"thirdPartyBillingSystem\":null}")).isNotNull();
	}

	@Test
	void orderCommentsIsOptionalAndDeserializesWhenPresent() throws Exception {
		assertThat(read("{\"poNumber\":\"PO-1\"}").orderComments()).isNull();
		assertThat(read("{\"orderComments\":\"Deliver to dock 3\"}").orderComments()).isEqualTo("Deliver to dock 3");
		assertThat(read("{\"orderComments\":\"\"}").orderComments()).isEmpty();
	}
}

