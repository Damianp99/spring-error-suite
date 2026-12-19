# Spring REST Error Handler

## Introduction
Spring REST Error Handler standardizes error responses for Spring Boot 3.x services using RFC 9457 `ProblemDetail`. It resolves status and metadata from `spring-error-catalog` and publishes handled errors through `spring-error-observability` when a `MeterRegistry` is available.

## Requirements
- Java 21+
- Spring Boot 3.5.16

## Installation
Build and install from the suite reactor until a public release is published:

```bash
./mvnw -B -pl spring-rest-error-handler -am install
```

Then depend on the local snapshot:

```xml
<dependency>
    <groupId>it.dlpm</groupId>
    <artifactId>spring-rest-error-handler</artifactId>
    <version>0.1.0-SNAPSHOT</version>
</dependency>
```

## Quickstart
1. Add the dependency to your microservice.
2. No manual `@ControllerAdvice` is required: the library autoconfigures `RestExceptionHandler` and, when Spring Security is on the classpath, `SecurityExceptionHandler`.
3. Trigger an error to see the standardized ProblemDetail response. Example controller:

```java
@RestController
@RequestMapping("/api/orders")
class OrderController {

    @GetMapping("/{id}")
    Order getOrder(@PathVariable String id) {
        throw new ResourceNotFoundException("Order %s not found".formatted(id));
    }
}
```

Example HTTP 404 response:

```json
{
  "type": "business.resource.not-found",
  "title": "Resource not found",
  "status": 404,
  "detail": "Order 42 not found",
  "code": "business.resource.not-found",
  "path": "/api/orders/42",
  "timestamp": "2025-11-13T15:36:00Z"
}
```

Validation errors include field-level details automatically:

```json
{
  "type": "validation.failed",
  "title": "Validation failed",
  "status": 400,
  "detail": "One or more fields are invalid",
  "code": "validation.failed",
  "errors": [
    {
      "field": "quantity",
      "object": "OrderRequest",
      "rejectedValue": -5,
      "message": "must be greater than or equal to 0"
    }
  ]
}
```

## Configuration properties
Prefix: `error-handler`

- `error-handler.include-stacktrace` (default: `NEVER`)
  - Controls stack trace exposure. Values: `NEVER`, `ALWAYS`, `ON_PARAM` (adds stacktrace only when the query parameter `trace=true` is present).
- `error-handler.message-localization` (default: `true`)
  - Enables message lookup via `MessageSource` and `Accept-Language`. Set to `false` to always use default fallback messages.
- `error-handler.type-base-uri` (default: unset)
  - If configured, the problem `type` becomes `<base-uri>/<code>`.
- `error-handler.logging-level` (default: `OFF`)
  - Logs handled exceptions at `OFF`, `ERROR`, `WARN`, or `DEBUG`.
- `error-handler.expose-internal-detail` (default: `false`)
  - Keeps generic 500 responses free from internal exception messages unless explicitly enabled.

Stack traces are disabled by default to avoid sensitive data exposure. Internal details for catch-all 500 responses are hidden by default as well. For local debugging, set `include-stacktrace=ALWAYS`, keep `ON_PARAM` and append `?trace=true`, or explicitly enable `expose-internal-detail=true`.

## Exception mapping overview
The handler produces ProblemDetail payloads for common Spring MVC and business exceptions, including:

- `MethodArgumentNotValidException` → 400 with `errors[]`
- `ConstraintViolationException` → 400 with `errors[]`
- `MissingServletRequestParameterException` → 400
- `MissingPathVariableException` → 400
- `MethodArgumentTypeMismatchException` → 400
- `HttpMessageNotReadableException` → 400
- `HttpMessageNotWritableException` → 500
- `HttpRequestMethodNotSupportedException` → 405
- `HttpMediaTypeNotSupportedException` → 415
- `HttpMediaTypeNotAcceptableException` → 406
- `NoHandlerFoundException` → 404
- `BusinessException` and subclasses → status defined by the exception (defaults to 409 when null) and `code` defined by `getCode()` (defaults to `business.generic`)
- `ResourceNotFoundException` → 404 with `code = "business.resource.not-found"`
- `EntityNotFoundException` (JPA) → 404 with `code = "business.resource.not-found"` and the same ProblemDetail shape used for `ResourceNotFoundException`
- `ConflictException` → 409 with `code = "business.conflict"`
- `UnprocessableEntityException` → 422 with `code = "business.unprocessable-entity"`
- `TooManyRequestsException` → 429 with `code = "business.too-many-requests"`
- `AuthenticationException` → 401 (when Spring Security is present)
- `AccessDeniedException` → 403
- Fallbacks for `IllegalArgumentException`, `IllegalStateException`, `NullPointerException`, and any other `Exception` → 500

Each payload includes a stable `code`, ISO timestamp `timestamp`, optional `traceId`, and the request `path`.

## Custom business exceptions
Extend `BusinessException` to attach a stable HTTP status and code:

```java
public class OrderAlreadyProcessedException extends BusinessException {

    public OrderAlreadyProcessedException(String orderId) {
        super("Order %s already processed".formatted(orderId));
    }

    @Override
    public HttpStatus getStatus() {
        return HttpStatus.CONFLICT;
    }

    @Override
    public String getCode() {
        return "business.order.already-processed";
    }
}
```

If `getCode()` is not overridden, the library falls back to `business.generic`.

## Notes for production
- No `application.yml` is packaged with the library; consumer services keep full control over configuration.
- Stack traces remain disabled unless explicitly enabled.
- Internal exception messages for generic 500 responses stay hidden unless `error-handler.expose-internal-detail=true`.
- Logging relies on `slf4j-api`; provide your preferred backend (e.g., Logback) in the consuming service.

## Build locally

```bash
./mvnw -B -Dgpg.skip=true verify
```
