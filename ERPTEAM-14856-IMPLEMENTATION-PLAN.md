# Implementation Plan: ERPTEAM-14856 — Order Submit Fails With Accepted Core Return Consent

## 1. Context & Root Cause

- **Ticket:** `ERPTEAM-14856` (Parent: `ERPART-4892`)
- **Title:** Bug: Order Submit Fails With Accepted Core Return Consent
- **Endpoint Flow:**
  ```
  Client / Postman (APIM caller)
     │  POST /ecommerce/parts/v1/order-submit
     ▼
  APIM
     │  POST /orchestration/api/v1/orders/order-submit
     ▼
  Orchestration ("Gateway" — this repo)
     │  POST /api/v1/orders/v2/orderSubmit
     ▼
  ATG / OLE / Ecommerce API
  ```
- **Observed Error:** HTTP `400 Bad Request` with `"errorMessage": "Order validation failed."` (forwarded verbatim from the downstream ATG/OLE response by `GlobalExceptionHandler.handleRestInvocation`).
- **Root Cause:** In the outbound DTO [OrderSubmitRequest.java](src/main/java/com/jlg/orchestration/dto/outbound/orderSubmit/OrderSubmitRequest.java), the `OrderDetail` record serializes the field as `"coreReturnTax"`, whereas the working direct ATG payload expects **`"coreReturnTaxAmount"`**.

---

## 2. Minimal-Change Approach (Matches Existing Pattern)

This repo already follows the pattern of keeping the Java record component name and overriding the JSON wire name with `@JsonProperty`:
- [TaxResponse.java](src/main/java/com/jlg/orchestration/dto/inbound/tax/TaxResponse.java): `@JsonProperty("coreReturnTaxAmount") BigDecimal coreReturnTax`
- [OrderDetailResponse.java](src/main/java/com/jlg/orchestration/dto/outbound/orderDetail/OrderDetailResponse.java): `@JsonProperty("status") String orderStatus`
- [ItemInfoResponse.java](src/main/java/com/jlg/orchestration/dto/outbound/itemInfo/ItemInfoResponse.java): `@JsonProperty("isSerialized") Boolean isSerialized`

Using `@JsonProperty("coreReturnTaxAmount")` on the outbound `OrderDetail.coreReturnTax` field produces the smallest possible diff while preserving full compatibility with MapStruct and all existing unit tests.

---

## 3. Proposed Changes

### 3.1 Production Code (1 file)

| File | Change |
|---|---|
| `src/main/java/com/jlg/orchestration/dto/outbound/orderSubmit/OrderSubmitRequest.java` | Add import `com.fasterxml.jackson.annotation.JsonProperty;` and annotate `String coreReturnTax` in `OrderDetail` with `@JsonProperty("coreReturnTaxAmount")`. |

```java
// Before
String coreReturnAmount,
String coreReturnTax,

// After
String coreReturnAmount,
@JsonProperty("coreReturnTaxAmount") String coreReturnTax,
```

### 3.2 Unit Tests (1 file)

| File | Change |
|---|---|
| `src/test/java/com/jlg/orchestration/mapper/orderSubmit/OrderSubmitRequestMapperTest.java` | Add a JSON serialization assertion (using `new ObjectMapper().valueToTree(...)`, matching the existing `equipmentSerialNumber` and `orderTpbs` checks in this file) verifying that the serialized outbound `orderDetails[0]` contains `"coreReturnTaxAmount": "4.13"` and does **not** contain `"coreReturnTax"`. |

Example test addition:
```java
@Test
void sendsCoreReturnTaxAmountKeyToOle() {
	var json = new ObjectMapper().valueToTree(mapper.toOleRequest(fullRequest(), "1"));
	var line = json.get("orderDetails").get(0);
	assertThat(line.get("coreReturnTaxAmount").asText()).isEqualTo("4.13");
	assertThat(line.has("coreReturnTax")).isFalse();
}
```

---

## 4. Impact Analysis

### Files / Components **NOT** Affected
- **Inbound API contract** (`dto/inbound/orderSubmit/OrderSubmitRequest.java`, `OrderController.java`, `OrderApi.java`): Unchanged. Callers/APIM continue sending `"coreReturnTax"` as before.
- **MapStruct mapper** (`OrderSubmitRequestMapper.java`): Unchanged. The Java record component name remains `coreReturnTax`, so auto-mapping continues to work with zero changes.
- **Service layer** (`OrderService.java`): Unchanged.
- **Exception handling** (`GlobalExceptionHandler.java`): Unchanged.
- **Other APIs / features** (Tax, Item Info, Cart, Shipping, Addresses, Pricing, Order Detail, Customer Details, WholeGoods): Completely unaffected — `outbound.orderSubmit.OrderSubmitRequest` is only used by `OrderService.submitOrder(...)` and its mapper/tests.
- **Existing tests:**
  - `OrderSubmitRequestJsonTest.java`: Unaffected (tests inbound contract).
  - `OrderServiceSubmitTest.java`: Unaffected (asserts Java accessor `ole.orderDetails().get(0).coreReturnTax()`).
  - `OrderControllerSubmitTest.java`: Unaffected.

### Behavioral Change
- Outbound HTTP POST body from Orchestration to ATG (`/api/v1/orders/v2/orderSubmit`) will change the JSON property inside `orderDetails[]` from `"coreReturnTax"` to `"coreReturnTaxAmount"`.
- **Risk:** If any downstream environment or older ATG endpoint still expects `"coreReturnTax"` instead of `"coreReturnTaxAmount"`, it would stop receiving `"coreReturnTax"`.

---

## 5. Verification Steps

1. Run targeted unit tests:
   ```powershell
   ./mvnw test -Dtest=OrderSubmitRequestMapperTest,OrderServiceSubmitTest,OrderSubmitRequestJsonTest,OrderControllerSubmitTest
   ```
   *(Or run the full suite with `./mvnw test`.)*
2. Deploy to QA and re-run the `ERPTEAM-14856` Postman request against `POST https://apim-t.jlg.com/ecommerce/parts/v1/order-submit` with part `GN233717EX`.
3. Verify in Orchestration outbound logs (`log-req-payload=true`) that the request sent to ATG contains `"coreReturnTaxAmount": "6.00"` (and not `"coreReturnTax"`).
4. Verify HTTP `201 Created` is returned with a valid `orderId`.

---

## 6. Open Questions (Confirm Before Implementing)

1. **Aswad's confirmation:** In the Slack thread, Aswad ended with *"wait, let me confirm it."* Has Aswad confirmed that ATG expects `coreReturnTaxAmount`?
2. **Inbound contract:** Should the **inbound** APIM/Orchestration request field remain `coreReturnTax` (recommended — minimal change, no breaking change for clients), or should it also be renamed?
3. **Annotation vs. Java field rename:** Is `@JsonProperty("coreReturnTaxAmount") String coreReturnTax` (matching `TaxResponse.java`, zero mapper/existing-test changes) acceptable, or do you prefer renaming the Java field to `coreReturnTaxAmount` and adding a MapStruct `@Mapping`?
4. **Other payload differences:** Aswad's working ATG payload also included fields that Orchestration currently does not send (`purchaseType: "PARTS"`, `campaignSerialNumbers: ["123"]`, `sellWarehouse`, `erpEnvironment`, `languageCode`, `orderTpbs`, `equipmentSerialNumber`). Should this change stay strictly scoped to `coreReturnTax` → `coreReturnTaxAmount`, or are any of those other fields also required by ATG?
