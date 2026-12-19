# spring-error-catalog

Centralized catalog of application errors for Spring Boot projects.

## What it provides

- Stable `error_code` definitions
- HTTP status mapping per code
- Default message, severity, and retryability metadata
- In-memory implementation and Spring Boot auto-configuration
- Suite defaults used by `spring-rest-error-handler`

## Quick start

```java
MapBackedErrorCatalog catalog = MapBackedErrorCatalog.of(
        new ErrorCatalogEntry(
                "business.resource.not-found",
                HttpStatus.NOT_FOUND,
                "The requested resource was not found",
                ErrorSeverity.MEDIUM,
                false
        )
);

ErrorCatalogEntry entry = catalog.getRequired("business.resource.not-found");
```

With auto-configuration, override or extend defaults:

```yaml
error-catalog:
  enabled: true
  use-defaults: true
  entries:
    - code: business.order.already-processed
      status: 409
      default-message: Order already processed
      severity: MEDIUM
      retryable: false
```

This module is part of the [Spring Error Suite](../README.md). Build it from the reactor root with `./mvnw -B verify`.
