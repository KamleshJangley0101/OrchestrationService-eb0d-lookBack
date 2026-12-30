# Implementation Plan: Add `lookBack` Query Parameter to Tech-Pubs GET API

**Ticket:** `ERPTEAM-15588` (Parent: `ERPART-4632`)  
**Endpoint:** `GET /api/v1/tech-manuals/updated`

---

## 1. Requirements Summary

- Add an optional `lookBack` query parameter (integer, in days) to `GET /api/v1/tech-manuals/updated`.
- **Default value:** `3` days when `lookBack` is not provided by the caller/APIM.
- **Valid range:** `1` to `14` days (inclusive).
  - Values `< 1` or `> 14` must return `400 Bad Request`.
  - Non-integer values (e.g., `lookBack=abc`) are handled by Spring + `GlobalExceptionHandler` (`MethodArgumentTypeMismatchException`) and return `400 Bad Request`.
- **Downstream forwarding:** Pass `lookBack` as a query parameter (`?lookBack={lookBack}`) to the WholeGoods `tech-manuals-updated` endpoint.

---

## 2. Proposed Changes (Minimal & Pattern-Aligned)

### 2.1 Configuration — `src/main/resources/application.properties`
Update the downstream path for `tech-manuals-updated` to include the `lookBack` URI template variable (matching the existing pattern used by `machine-specs` and `order-detail`):

```properties
api-outbound.services.tech-manuals-updated.path=/wholegoods/api/v1/tech-manuals/updated?lookBack={lookBack}
```

### 2.2 OpenAPI Contract — `src/main/java/com/jlg/orchestration/controller/TechManualsApi.java`
- Update `getUpdatedTechManuals(...)` signature to accept `Integer lookBack`.
- Add `@Parameter(in = ParameterIn.QUERY, name = "lookBack", required = false, description = "Number of days to look back for updated tech manuals (1 to 14); defaults to 3", example = "3")` (matching the `@Parameter` style in `BirthCertificateApi.java`).
- Update the `@Operation` description and `400` `@ApiResponse` description to mention `lookBack` range validation (`1` to `14`).

### 2.3 Controller — `src/main/java/com/jlg/orchestration/controller/TechManualsController.java`
- Update `getUpdatedTechManuals(...)` to accept:
  ```java
  @RequestParam(name = "lookBack", required = false, defaultValue = "3") Integer lookBack
  ```
  (consistent with `BirthCertificateController.java`'s `@RequestParam(required = false, defaultValue = ...)` pattern).
- Add a helper/inline range check consistent with the existing `ResponseStatusException` validation pattern in `TechManualsController`:
  ```java
  if (lookBack < 1 || lookBack > 14) {
      throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
              "Query parameter 'lookBack' must be between 1 and 14");
  }
  ```
  *(Using `ResponseStatusException` matches `customerNumber` and `customerType` validation in the same controller and works directly with `GlobalExceptionHandler` and `MockMvcBuilders.standaloneSetup`.)*
- Pass `lookBack` to `techManualsService.getUpdatedTechManuals(customerNumber.trim(), resolveCustomerType(customerType), lookBack)`.

### 2.4 Service — `src/main/java/com/jlg/orchestration/service/TechManualsService.java`
- Update `getUpdatedTechManuals(String customerNumber, String customerType, Integer lookBack)`:
  - Guard against `null` defensively (if called directly in code/tests without controller default, fall back to `3`).
  - Pass `lookBack` as the `uriVariables` argument to `RestApiClient.get(...)`:
    ```java
    apiClient.get(
            gatewayApisBaseUrl,
            TECH_MANUALS_UPDATED_API,
            com.jlg.orchestration.dto.outbound.techManuals.UpdatedTechManualsResponse.class,
            effectiveLookBack);
    ```

### 2.5 Unit Tests
1. **`src/test/java/com/jlg/orchestration/controller/TechManualsControllerTest.java`**
   - Update existing `getUpdatedTechManuals_*` tests to expect the `lookBack` argument (default `3` when omitted).
   - Add test cases:
     - Explicit valid `lookBack` (e.g., `1`, `7`, `14`) delegates the value to `TechManualsService`.
     - `lookBack=0` and `lookBack=-1` return `400 Bad Request` without calling `TechManualsService`.
     - `lookBack=15` returns `400 Bad Request` without calling `TechManualsService`.
     - Non-numeric `lookBack=abc` returns `400 Bad Request` without calling `TechManualsService`.
2. **`src/test/java/com/jlg/orchestration/service/TechManualsServiceTest.java`**
   - Update existing `getUpdatedTechManuals_*` tests to pass `lookBack` and verify `apiClient.get(..., lookBack)` is invoked.
   - Add test verifying `null` `lookBack` defaults to `3` when calling `apiClient.get(...)`.

---

## 3. Impact Analysis (Affected Code & Features)

### Directly Affected
| File | Change | Impact |
| :--- | :--- | :--- |
| `src/main/resources/application.properties` | Append `?lookBack={lookBack}` to `api-outbound.services.tech-manuals-updated.path` | Only affects outbound calls for service key `tech-manuals-updated`. |
| `src/main/java/com/jlg/orchestration/controller/TechManualsApi.java` | Add `lookBack` parameter & Swagger docs to `getUpdatedTechManuals` | Updates OpenAPI/Swagger spec for `GET /api/v1/tech-manuals/updated`. |
| `src/main/java/com/jlg/orchestration/controller/TechManualsController.java` | Add `@RequestParam` `lookBack` (default `3`) and `1..14` range check | Only affects `GET /api/v1/tech-manuals/updated`. |
| `src/main/java/com/jlg/orchestration/service/TechManualsService.java` | Add `lookBack` parameter to `getUpdatedTechManuals` and pass to `apiClient.get` | Method signature change on `TechManualsService.getUpdatedTechManuals`. |
| `TechManualsControllerTest.java` & `TechManualsServiceTest.java` | Update existing mocks/verifications & add `lookBack` test cases | Test-only changes. |

### Not Affected (Zero Impact)
- **`POST /api/v1/tech-manuals/search`** (`searchUpdatedTechManuals` in `TechManualsController` / `TechManualsService`): untouched.
- **`RestApiClient`**: already supports `uriVariables` in `get(baseUrl, serviceName, responseType, Object... uriVariables)`; no changes needed.
- **`GlobalExceptionHandler`**: already handles `ResponseStatusException` and `MethodArgumentTypeMismatchException`; no changes needed.
- **All other endpoints** (`BirthCertificateController`, `CustomerDetailsController`, `OrderController`, `StatusController`, etc.): untouched.
- **Existing callers** of `GET /api/v1/tech-manuals/updated` that omit `lookBack`: backward-compatible (defaults to `3` and sends `lookBack=3` downstream).

---

## 4. Verification Steps

1. Run unit tests:
   ```powershell
   .\mvnw.cmd test -Dtest=TechManualsControllerTest,TechManualsServiceTest
   ```
2. Run full test suite to confirm zero regressions across all features:
   ```powershell
   .\mvnw.cmd test
   ```
