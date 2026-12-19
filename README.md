# Spring Error Suite

[![CI](https://github.com/Damianp99/spring-error-suite/actions/workflows/build.yml/badge.svg)](https://github.com/Damianp99/spring-error-suite/actions/workflows/build.yml)

Multi-module Spring Boot library for a single, consistent error contract across REST APIs and observability:

1. `spring-error-catalog` — stable error codes, HTTP status, severity, and retryability metadata
2. `spring-rest-error-handler` — RFC 9457 `ProblemDetail` (`application/problem+json`) exception mapping
3. `spring-error-observability` — Micrometer counters (`app.errors.total`) and OpenTelemetry span attributes
4. `spring-error-demo` — runnable Spring Boot demo app wiring all three modules with Actuator metrics

The handler resolves status and metadata from the catalog, renders RFC 9457 responses, and publishes each handled error when a `MeterRegistry` is available.

## Requirements

- Java 21
- Spring Boot 3.5.16

## Build and local install

```bash
./mvnw -B -Dgpg.skip=true verify
```

Current release: `0.1.0` (distributed via GitHub Releases; not published to Maven Central). Install artifacts into your local Maven repository from this reactor:

```bash
./mvnw -B -Dgpg.skip=true install
```

Run the demo app:

```bash
./mvnw -pl spring-error-demo spring-boot:run
```

## Modules

| Module | Role |
| --- | --- |
| [spring-error-catalog](spring-error-catalog/README.md) | Catalog lookup and Spring Boot auto-configuration |
| [spring-rest-error-handler](spring-rest-error-handler/README.md) | RFC 9457 REST exception mapping |
| [spring-error-observability](spring-error-observability/README.md) | Micrometer and OpenTelemetry bridge |
| [spring-error-demo](spring-error-demo/README.md) | End-to-end runnable Spring Boot demo |
