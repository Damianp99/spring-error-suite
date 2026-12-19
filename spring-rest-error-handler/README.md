# Spring REST Error Handler

This repository provides a Spring Boot library that centralizes and standardizes REST error handling with Spring 6 / Spring Boot 3 `ProblemDetail`.

For full installation and usage guides, see:
- English: `README_EN.md`
- Italiano: `README_IT.md`
- Espanol: `README_ES.md`

## Core principles
- Consistent RFC 9457 payloads across the API surface
- Stable application error codes exposed as both `type` and `code`
- Secure defaults: no stacktrace unless enabled, no internal 500 detail unless opted in
- Optional localization through `MessageSource` and `Accept-Language`
- Auto-configuration for both MVC and Spring Security scenarios

## Testing conventions
- Keep tests behavior-oriented with explicit Arrange/Act/Assert sections.
- Prefer AssertJ assertions for richer diagnostics over minimal equality checks.
- Use `@Nested` classes to group scenarios by behavior and preconditions.
- Use `@ParameterizedTest` for policy matrices and edge-case permutations.
- Use direct unit tests for branching logic and add at least one MockMvc test for HTTP payload contracts.
- With Mockito, mock collaborators only when needed and assert externally visible behavior.

## Architecture at a glance
- `RestExceptionHandler` maps Spring MVC and domain exceptions to normalized `ProblemDetail` payloads.
- Missing-resource exceptions from both domain (`ResourceNotFoundException`) and persistence (`EntityNotFoundException`) are normalized to the same 404 ProblemDetail contract.
- `SecurityExceptionHandler` is auto-configured when Spring Security is on the classpath and handles `AuthenticationException` (401) and `AccessDeniedException` (403).
- `ProblemFactory` creates payloads enriched with `code`, `timestamp`, `path`, and optional `traceId` / `stacktrace`.

## Adoption flow
1. Add the dependency to your service.
2. Keep or add a `MessageSource` if you want localized messages; otherwise fallback messages are used.
3. Configure optional properties under the `error-handler` prefix:
   - `include-stacktrace`: `NEVER` | `ALWAYS` | `ON_PARAM`
   - `message-localization`: `true` | `false`
   - `type-base-uri`: optional base URI for the problem `type`
   - `logging-level`: `OFF` | `ERROR` | `WARN` | `DEBUG`
   - `expose-internal-detail`: `true` | `false` (default `false`)
4. Throw built-in domain exceptions such as `ResourceNotFoundException`, `ConflictException`, `UnprocessableEntityException`, `TooManyRequestsException`, or extend `BusinessException` and override `getStatus()` / `getCode()`.

## Sample payload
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

## Why this approach
- Aligns with RFC 9457 while keeping pragmatic operational extensions
- Reduces boilerplate in consumer services
- Makes client-side handling and cross-service analytics easier through stable codes

## License
This project is distributed under the terms of the `LICENSE` file included in the repository.