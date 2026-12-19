# spring-error-demo

Runnable Spring Boot application demonstrating all three modules of [spring-error-suite](../README.md) wired together:

- `spring-error-catalog` — centralized error codes, HTTP statuses, severity, and retryability
- `spring-rest-error-handler` — RFC 9457 `application/problem+json` responses
- `spring-error-observability` — Micrometer `app.errors.total` counter exposed via Spring Boot Actuator

## Run locally

From the root of `spring-error-suite`:

```bash
./mvnw -B -Dgpg.skip=true install -DskipTests
./mvnw -pl spring-error-demo spring-boot:run
```

## Example requests

### 200 OK — existing order

```bash
curl -s http://localhost:8080/api/orders/ORD-100
```

### 404 Not Found — catalog-backed `ProblemDetail`

```bash
curl -i http://localhost:8080/api/orders/ORD-404
```

```json
{
  "type": "about:blank",
  "title": "Not Found",
  "status": 404,
  "detail": "Order 'ORD-404' was not found",
  "instance": "/api/orders/ORD-404",
  "code": "business.resource.not-found",
  "severity": "MEDIUM",
  "retryable": false
}
```

### 400 Bad Request — Bean Validation failure

```bash
curl -i -X POST http://localhost:8080/api/orders \
  -H "Content-Type: application/json" \
  -d '{"orderId":"","quantity":0}'
```

### 409 Conflict — duplicate order

```bash
curl -i -X POST http://localhost:8080/api/orders \
  -H "Content-Type: application/json" \
  -d '{"orderId":"ORD-100","quantity":3}'
```

### 500 Internal Server Error — unexpected exception

```bash
curl -i http://localhost:8080/api/orders/boom
```

### Inspect Micrometer error counter

```bash
curl -s http://localhost:8080/actuator/metrics/app.errors.total
```
