package it.dlpm.springerrorobservability.service;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import io.opentelemetry.api.common.AttributeKey;
import io.opentelemetry.api.trace.Span;
import io.opentelemetry.api.trace.StatusCode;
import io.opentelemetry.context.Scope;
import io.opentelemetry.sdk.OpenTelemetrySdk;
import io.opentelemetry.sdk.testing.exporter.InMemorySpanExporter;
import io.opentelemetry.sdk.trace.SdkTracerProvider;
import io.opentelemetry.sdk.trace.data.SpanData;
import io.opentelemetry.sdk.trace.export.SimpleSpanProcessor;
import it.dlpm.springerrorobservability.autoconfigure.ErrorObservabilityProperties;
import it.dlpm.springerrorobservability.model.ObservedErrorEvent;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class ErrorObservationPublisherTest {

    @Test
    void shouldPublishCounterWithAllDefaultTags() {
        SimpleMeterRegistry registry = new SimpleMeterRegistry();
        ErrorObservabilityProperties properties = new ErrorObservabilityProperties();
        ErrorObservationPublisher publisher = new ErrorObservationPublisher(registry, properties);

        ObservedErrorEvent event = new ObservedErrorEvent(
                "business.resource.not-found",
                404,
                "/customers/{id}",
                "GET",
                "MEDIUM",
                false
        );

        publisher.publish(event, null);

        Counter counter = registry.find("app.errors.total")
                .tags(
                        "error_code", "business.resource.not-found",
                        "http_status", "404",
                        "route", "/customers/{id}",
                        "method", "GET",
                        "severity", "MEDIUM",
                        "retryable", "false"
                )
                .counter();

        assertThat(counter).isNotNull();
        assertThat(counter.count()).isEqualTo(1.0d);
    }

    @Test
    void shouldNotPublishWhenDisabled() {
        SimpleMeterRegistry registry = new SimpleMeterRegistry();
        ErrorObservabilityProperties properties = new ErrorObservabilityProperties();
        properties.setEnabled(false);
        ErrorObservationPublisher publisher = new ErrorObservationPublisher(registry, properties);

        publisher.publish(new ObservedErrorEvent("x", 500, "/x", "GET", "HIGH", false), null);

        Counter counter = registry.find("app.errors.total").counter();
        assertThat(counter).isNull();
    }

    @Test
    void shouldFallbackUnknownTagValuesWhenBlankOrNull() {
        SimpleMeterRegistry registry = new SimpleMeterRegistry();
        ErrorObservabilityProperties properties = new ErrorObservabilityProperties();
        ErrorObservationPublisher publisher = new ErrorObservationPublisher(registry, properties);

        publisher.publish(new ObservedErrorEvent(" ", 500, null, "", null, true), null);

        Counter counter = registry.find("app.errors.total")
                .tags(
                        "error_code", "unknown",
                        "http_status", "500",
                        "route", "unknown",
                        "method", "unknown",
                        "severity", "unknown",
                        "retryable", "true"
                )
                .counter();

        assertThat(counter).isNotNull();
        assertThat(counter.count()).isEqualTo(1.0d);
    }

    @Test
    void shouldIgnoreNullEvent() {
        SimpleMeterRegistry registry = new SimpleMeterRegistry();
        ErrorObservationPublisher publisher = new ErrorObservationPublisher(registry, new ErrorObservabilityProperties());

        publisher.publish(null, new IllegalStateException("ignored"));

        assertThat(registry.find("app.errors.total").counter()).isNull();
    }

    @Test
    void shouldHonorDisabledTagFlagsAndCustomMetricName() {
        SimpleMeterRegistry registry = new SimpleMeterRegistry();
        ErrorObservabilityProperties properties = new ErrorObservabilityProperties();
        properties.setMetricName("custom.errors");
        properties.setIncludeErrorCode(false);
        properties.setIncludeStatus(false);
        properties.setIncludeRoute(false);
        properties.setIncludeMethod(false);
        properties.setIncludeSeverity(false);
        properties.setIncludeRetryable(false);
        ErrorObservationPublisher publisher = new ErrorObservationPublisher(registry, properties);

        publisher.publish(sampleEvent(404), null);

        Counter counter = registry.find("custom.errors").counter();
        assertThat(counter).isNotNull();
        assertThat(counter.count()).isEqualTo(1.0d);
        assertThat(counter.getId().getTags()).isEmpty();
    }

    @Test
    void shouldKeepEnabledTagsWhenOthersAreDisabled() {
        SimpleMeterRegistry registry = new SimpleMeterRegistry();
        ErrorObservabilityProperties properties = new ErrorObservabilityProperties();
        properties.setIncludeRoute(false);
        properties.setIncludeMethod(false);
        properties.setIncludeSeverity(false);
        properties.setIncludeRetryable(false);
        ErrorObservationPublisher publisher = new ErrorObservationPublisher(registry, properties);

        publisher.publish(sampleEvent(404), null);

        Counter counter = registry.find("app.errors.total")
                .tags("error_code", "business.resource.not-found", "http_status", "404")
                .counter();
        assertThat(counter).isNotNull();
        assertThat(counter.getId().getTag("route")).isNull();
        assertThat(counter.getId().getTag("method")).isNull();
    }

    @Test
    void shouldEnrichCurrentSpanAndMarkServerErrors() {
        InMemorySpanExporter exporter = InMemorySpanExporter.create();
        SdkTracerProvider tracerProvider = SdkTracerProvider.builder()
                .addSpanProcessor(SimpleSpanProcessor.create(exporter))
                .build();
        OpenTelemetrySdk openTelemetry = OpenTelemetrySdk.builder()
                .setTracerProvider(tracerProvider)
                .build();
        ErrorObservationPublisher publisher = new ErrorObservationPublisher(
                new SimpleMeterRegistry(), new ErrorObservabilityProperties());

        Span span = openTelemetry.getTracer("test").spanBuilder("request").startSpan();
        SpanData recorded;
        try (Scope scope = span.makeCurrent()) {
            publisher.publish(sampleEvent(500), new IllegalStateException("boom"));
            span.end();
            recorded = exporter.getFinishedSpanItems().getFirst();
        } finally {
            tracerProvider.close();
        }
        assertThat(recorded.getAttributes().get(AttributeKey.stringKey("error.code")))
                .isEqualTo("business.resource.not-found");
        assertThat(recorded.getAttributes().get(AttributeKey.longKey("http.status_code"))).isEqualTo(500L);
        assertThat(recorded.getAttributes().get(AttributeKey.stringKey("http.route"))).isEqualTo("/customers/{id}");
        assertThat(recorded.getAttributes().get(AttributeKey.stringKey("http.method"))).isEqualTo("GET");
        assertThat(recorded.getAttributes().get(AttributeKey.stringKey("error.severity"))).isEqualTo("MEDIUM");
        assertThat(recorded.getAttributes().get(AttributeKey.booleanKey("error.retryable"))).isFalse();
        assertThat(recorded.getStatus().getStatusCode()).isEqualTo(StatusCode.ERROR);
        assertThat(recorded.getEvents()).isNotEmpty();
    }

    @Test
    void shouldLeaveClientErrorSpanWithoutErrorStatus() {
        InMemorySpanExporter exporter = InMemorySpanExporter.create();
        SdkTracerProvider tracerProvider = SdkTracerProvider.builder()
                .addSpanProcessor(SimpleSpanProcessor.create(exporter))
                .build();
        OpenTelemetrySdk openTelemetry = OpenTelemetrySdk.builder()
                .setTracerProvider(tracerProvider)
                .build();
        ErrorObservabilityProperties properties = new ErrorObservabilityProperties();
        properties.setIncludeErrorCode(false);
        properties.setIncludeStatus(false);
        properties.setIncludeRoute(false);
        properties.setIncludeMethod(false);
        properties.setIncludeSeverity(false);
        properties.setIncludeRetryable(false);
        ErrorObservationPublisher publisher = new ErrorObservationPublisher(new SimpleMeterRegistry(), properties);

        Span span = openTelemetry.getTracer("test").spanBuilder("request").startSpan();
        SpanData recorded;
        try (Scope scope = span.makeCurrent()) {
            publisher.publish(sampleEvent(404), null);
            span.end();
            recorded = exporter.getFinishedSpanItems().getFirst();
        } finally {
            tracerProvider.close();
        }
        assertThat(recorded.getAttributes().get(AttributeKey.stringKey("error.code"))).isNull();
        assertThat(recorded.getStatus().getStatusCode()).isEqualTo(StatusCode.UNSET);
        assertThat(recorded.getEvents()).isEmpty();
    }

    private static ObservedErrorEvent sampleEvent(int status) {
        return new ObservedErrorEvent(
                "business.resource.not-found",
                status,
                "/customers/{id}",
                "GET",
                "MEDIUM",
                false
        );
    }
}
