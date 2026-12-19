package it.dlpm.springerrorobservability.service;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Tag;
import io.opentelemetry.api.trace.Span;
import io.opentelemetry.api.trace.StatusCode;
import it.dlpm.springerrorobservability.autoconfigure.ErrorObservabilityProperties;
import it.dlpm.springerrorobservability.model.ObservedErrorEvent;

import java.util.ArrayList;
import java.util.List;

/**
 * Publishes handled errors to Micrometer and enriches the current OpenTelemetry span.
 */
public class ErrorObservationPublisher {

    private static final String UNKNOWN = "unknown";

    private final MeterRegistry meterRegistry;
    private final ErrorObservabilityProperties properties;

    /**
     * Creates a publisher with registry and properties.
     */
    public ErrorObservationPublisher(MeterRegistry meterRegistry, ErrorObservabilityProperties properties) {
        this.meterRegistry = meterRegistry;
        this.properties = properties;
    }

    /**
     * Publishes one handled error event.
     *
     * @param event handled error metadata
     * @param throwable original exception if available
     */
    public void publish(ObservedErrorEvent event, Throwable throwable) {
        if (event == null || !properties.isEnabled()) {
            return;
        }

        Counter.builder(properties.getMetricName())
                .tags(toTags(event))
                .register(meterRegistry)
                .increment();

        enrichCurrentSpan(event, throwable);
    }

    private Iterable<Tag> toTags(ObservedErrorEvent event) {
        List<Tag> tags = new ArrayList<>();
        if (properties.isIncludeErrorCode()) {
            tags.add(Tag.of("error_code", sanitize(event.errorCode())));
        }
        if (properties.isIncludeStatus()) {
            tags.add(Tag.of("http_status", String.valueOf(event.httpStatus())));
        }
        if (properties.isIncludeRoute()) {
            tags.add(Tag.of("route", sanitize(event.route())));
        }
        if (properties.isIncludeMethod()) {
            tags.add(Tag.of("method", sanitize(event.method())));
        }
        if (properties.isIncludeSeverity()) {
            tags.add(Tag.of("severity", sanitize(event.severity())));
        }
        if (properties.isIncludeRetryable()) {
            tags.add(Tag.of("retryable", String.valueOf(event.retryable())));
        }
        return tags;
    }

    private void enrichCurrentSpan(ObservedErrorEvent event, Throwable throwable) {
        Span span = Span.current();
        if (!span.getSpanContext().isValid()) {
            return;
        }

        if (properties.isIncludeErrorCode()) {
            span.setAttribute("error.code", sanitize(event.errorCode()));
        }
        if (properties.isIncludeStatus()) {
            span.setAttribute("http.status_code", event.httpStatus());
        }
        if (properties.isIncludeRoute()) {
            span.setAttribute("http.route", sanitize(event.route()));
        }
        if (properties.isIncludeMethod()) {
            span.setAttribute("http.method", sanitize(event.method()));
        }
        if (properties.isIncludeSeverity()) {
            span.setAttribute("error.severity", sanitize(event.severity()));
        }
        if (properties.isIncludeRetryable()) {
            span.setAttribute("error.retryable", event.retryable());
        }

        if (throwable != null) {
            span.recordException(throwable);
        }
        if (event.httpStatus() >= 500) {
            span.setStatus(StatusCode.ERROR);
        }
    }

    private String sanitize(String value) {
        return value == null || value.isBlank() ? UNKNOWN : value;
    }
}
