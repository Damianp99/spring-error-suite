# spring-error-observability

Micrometer + OpenTelemetry bridge for standardized error observability in Spring applications.

## What it provides

- Counter metric for handled errors (`app.errors.total` by default)
- Stable tags (`error_code`, `http_status`, `route`, `method`, `severity`, `retryable`)
- Span enrichment for current trace (`error.code`, `http.status_code`, `http.route`, etc.)
- Spring Boot auto-configuration + tunable properties
- Safe startup when no `MeterRegistry` bean is present

## Quick start

```java
ObservedErrorEvent event = new ObservedErrorEvent(
        "business.resource.not-found",
        404,
        "/customers/{id}",
        "GET",
        "MEDIUM",
        false
);

errorObservationPublisher.publish(event, null);
```

`spring-rest-error-handler` publishes this event automatically after a handled REST error.

## Configuration

```yaml
error-observability:
  enabled: true
  metric-name: app.errors.total
  include-error-code: true
  include-status: true
  include-route: true
  include-method: true
  include-severity: true
  include-retryable: true
```

A `MeterRegistry` is required to publish metrics. Add Actuator, or declare a registry bean.

This module is part of the [Spring Error Suite](../README.md). Build it from the reactor root with `./mvnw -B verify`.
