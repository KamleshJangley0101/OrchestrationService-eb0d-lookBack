# OLE Microservice Coding Standards

These instructions apply to all OLE microservices. Follow them when generating or modifying code.

---

## Package Structure

```
com.jlg.ole.<service>/
  Application.java
  client/
    <Name>ApiProperties.java        # @ConfigurationProperties for outbound HTTP
    RestApiClient.java
    RestClientConfig.java
    interceptor/
      BasicAuthInterceptor.java
      HeaderForwardingInterceptor.java
      OutboundApiLoggingInterceptor.java
      TraceContextPropagationInterceptor.java
  config/
  controller/
  dto/
    inbound/                        # shapes exposed to the caller (inbound API contract)
      error/
        ErrorResponse.java
        FieldValidationError.java
    outbound/                       # shapes sent/received by downstream REST calls
  exception/
    GlobalExceptionHandler.java
    OutboundApiException.java
  filter/
    InboundApiLoggingFilter.java
    InboundApiProperties.java
    TraceContextFilter.java
  mapper/
  service/
```

---

## Naming Conventions

| Concept | Pattern | Example |
|---|---|---|
| Inbound servlet filter | `Inbound*Filter` | `InboundApiLoggingFilter` |
| Inbound config properties | `Inbound*Properties` | `InboundApiProperties` |
| Outbound RestClient interceptor | `Outbound*Interceptor` | `OutboundApiLoggingInterceptor` |
| Outbound config properties | `Outbound*Properties` | `OutboundApiProperties` |
| Field holding `OutboundApiProperties` | `outboundApiProperties` | — |
| Field holding `InboundApiProperties` | `inboundApiProperties` | — |

---

## Servlet Filter Order (`filter/`)

All filters must declare an explicit `@Order`. Lower value runs first.

```java
@Component
@Order(1)                         // TraceContextFilter — always first
public class TraceContextFilter extends OncePerRequestFilter { ... }

@Component
@Order(2)                         // logging runs after MDC is seeded
public class InboundApiLoggingFilter extends OncePerRequestFilter { ... }
```

Add new filters after order 2 with incrementing values.

---

## Trace Context (`TraceContextFilter`)

- Header/MDC key for trace: `jlg-trace-id` (constant `TraceContextFilter.TRACE_ID_HEADER`)
- Header/MDC key for session: `ole-session-id` (constant `TraceContextFilter.SESSION_ID_HEADER`)
- Generate a UUID when `jlg-trace-id` is absent; echo the resolved value on the response.
- Always clear MDC keys in a `finally` block after the filter chain.
- `TraceContextPropagationInterceptor` forwards both headers to every outbound RestClient call via MDC.

---

## RestClient Interceptor Order (`client/interceptor/`)

Register interceptors on `RestClient.Builder` in this fixed sequence:

1. `TraceContextPropagationInterceptor` — propagates MDC headers
2. `HeaderForwardingInterceptor` — forwards nominated inbound headers (if configured)
3. `BasicAuthInterceptor` — injects `Authorization` (if `auth-type` is set)
4. `OutboundApiLoggingInterceptor` — **always last** so it captures all headers, including `Authorization`

---

## Logging

### Log format (Logback)
```
%d{yyyy-MM-dd HH:mm:ss} | %5p | OLE-<SERVICE> | ole-session-id: %mdc{ole-session-id:-NONE} | jlg-trace-id: %mdc{jlg-trace-id:-NONE} | %c{1}.%L | %m%n
```
- Application log level: `com.jlg.ole` → DEBUG; root → INFO.
- Request/response bodies are logged at DEBUG only.

### Security — header masking
The `Authorization` header must **never** be logged in full. Use `maskHeaders()` and show only the last 4 characters:

```java
private static String maskHeaders(HttpHeaders headers) {
    StringBuilder sb = new StringBuilder("[");
    headers.forEach((name, values) -> {
        if (sb.length() > 1) sb.append(", ");
        sb.append(name).append(":");
        if ("Authorization".equalsIgnoreCase(name)) {
            String val = values.isEmpty() ? "" : values.get(0);
            String masked = val.length() > 4 ? "****" + val.substring(val.length() - 4) : "****";
            sb.append("[").append(masked).append("]");
        } else {
            sb.append(values);
        }
    });
    return sb.append("]").toString();
}
```

Apply `maskHeaders()` to every log statement that prints headers (both request and response).

---

## Configuration Properties

### Outbound (`api-outbound`)

```properties
api-outbound.services.defaults.connect-timeout=30s
api-outbound.services.defaults.read-timeout=30s
api-outbound.services.defaults.max-retries=2
api-outbound.services.defaults.retry-delay=1000
api-outbound.services.defaults.retry-multiplier=2.0
api-outbound.services.defaults.retry-enabled=false
api-outbound.services.defaults.headers[Content-Type]=application/json
api-outbound.services.defaults.headers-to-propagate=X-Customer-Number
api-outbound.services.defaults.log-request=true
api-outbound.services.defaults.log-response=true
api-outbound.services.defaults.log-req-payload=true
api-outbound.services.defaults.log-res-payload=true

api-outbound.services.<name>.path=/api/v1/...
api-outbound.services.<name>.auth-type=ole
api-outbound.services.<name>.retry-enabled=true

api-outbound.auth-types.ole.username=${OLE_API_USERNAME}
api-outbound.auth-types.ole.password=${OLE_API_PASSWORD}
```

- Per-service entries inherit from `defaults`; explicit values override defaults.
- **Never** set `auth-type` under `defaults` — it would leak credentials to every future service.
- Credentials must come from environment variables — never hardcode them.
- Retry is disabled in `defaults`; opt individual services in by setting `retry-enabled=true`.

### Inbound (`api-inbound`)

```properties
api-inbound.services.defaults.log-request=true
api-inbound.services.defaults.log-response=true
api-inbound.services.defaults.log-req-payload=true
api-inbound.services.defaults.log-res-payload=true
```

Per-path overrides use Spring `PathPatternParser` patterns (Ant wildcards supported).

### Retry

Retry is configured per service under `api-outbound.services.<name>.*`:

```properties
api-outbound.services.<name>.retry-enabled=true
api-outbound.services.<name>.max-retries=2
api-outbound.services.<name>.retry-delay=1000
api-outbound.services.<name>.retry-multiplier=2.0
```

---

## Retry (`RestApiClient`)

- `post()` and `get()` check `retry-enabled` and delegate via the Spring AOP proxy (`self`) to `postRetryable` / `getRetryable` so the retry advice applies correctly.
- `@Retryable` methods retry only on `OutboundApiException` where `statusCode >= 500`; 4xx propagates immediately.
- `@Recover` methods throw a new `OutboundApiException` with status `503` when retries are exhausted.

---

## Error Handling

- All domain exceptions extend `RuntimeException`.
- `OutboundApiException` carries the HTTP status code from the downstream call.
- `GlobalExceptionHandler` (`@RestControllerAdvice`) maps exceptions to a uniform JSON body (RFC 7807).
  Non-validation error:
  ```json
  {
    "title": "Bad Gateway",
    "status": 502,
    "detail": "Downstream service returned 502",
    "instance": "/v1/orders/shipping-options"
  }
  ```
  Validation error (`422` only):
  ```json
  {
    "title": "Validation Failed",
    "status": 422,
    "detail": "The request contains 1 invalid field.",
    "instance": "/v1/orders/shipping-options",
    "errors": [{ "field": "shipToNumber", "message": "must not be blank" }]
  }
  ```
  `errors` is only present for `422` validation failures and is omitted (not null) for all other responses via `@JsonInclude(NON_NULL)`.
- Generic `Exception` handlers must log the exception server-side and return a fixed, non-revealing `detail` — never `ex.getMessage()`.
- Never expose stack traces in responses.

---

## Secrets

- Secrets (passwords, API keys) are injected via environment variables using `${ENV_VAR:}` syntax.
- `BasicAuthInterceptor` Base64-encodes credentials once at construction; credentials are never stored as plain text after that point.
- The `Authorization` header value must be masked in all log output (see [Logging](#logging)).

---

## Inbound Security

- Inbound HTTP Basic Auth is enforced by `SecurityConfig` via `spring.security.user.*`.
- `security.inbound.enabled=true` is the secure default; override to `false` only in a local/dev profile.
- Credentials are supplied via `OLE_INBOUND_USERNAME` / `OLE_INBOUND_PASSWORD` environment variables.
- Actuator endpoints (`/actuator/prometheus`, `/actuator/health`) and API docs (`/swagger-ui.html`, `/api-docs`) are always publicly accessible.
- `requestMatchers` paths must **not** include the `server.servlet.context-path` prefix — Spring Security strips it before matching.

---

## DTO Layout

- `dto/inbound/` — request/response shapes that form the inbound API contract (exposed to callers).
  - `dto/inbound/error/` — `ErrorResponse` and `FieldValidationError` (error contract for all endpoints).
- `dto/outbound/` — request/response shapes exchanged with downstream REST services.
- Use Java `record` types for immutable DTOs where possible.
- MapStruct mappers (`mapper/`) translate between `inbound` and `outbound` shapes; mapper interfaces carry no implementation logic.

---

## Observability

- Expose Prometheus metrics at `/actuator/prometheus` via `micrometer-registry-prometheus`.
- Tag all metrics with `application=${spring.application.name}`.
- API docs: SpringDoc OpenAPI at `/swagger-ui.html` and `/api-docs`.
