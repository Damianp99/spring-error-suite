package it.dlpm.springresterrorhandler.exception;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import it.dlpm.springerrorcatalog.core.DefaultErrorCatalog;
import it.dlpm.springerrorcatalog.core.MapBackedErrorCatalog;
import it.dlpm.springerrorcatalog.model.ErrorCatalogEntry;
import it.dlpm.springerrorcatalog.model.ErrorSeverity;
import it.dlpm.springerrorobservability.autoconfigure.ErrorObservabilityProperties;
import it.dlpm.springerrorobservability.service.ErrorObservationPublisher;
import it.dlpm.springresterrorhandler.autoconfigure.ErrorHandlerProperties;
import it.dlpm.springresterrorhandler.observe.HandledErrorSupport;
import org.junit.jupiter.api.Test;
import org.springframework.context.support.StaticMessageSource;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.context.request.ServletWebRequest;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.HandlerMapping;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

class HandledErrorSupportTest {

    @Test
    void handlerUsesCatalogStatusAndPublishesMetric() {
        SimpleMeterRegistry registry = new SimpleMeterRegistry();
        ErrorObservationPublisher publisher = new ErrorObservationPublisher(registry, new ErrorObservabilityProperties());
        MapBackedErrorCatalog catalog = MapBackedErrorCatalog.of(
                new ErrorCatalogEntry(
                        "business.resource.not-found",
                        HttpStatus.NOT_FOUND,
                        "The requested resource was not found",
                        ErrorSeverity.MEDIUM,
                        false
                )
        );
        ErrorHandlerProperties properties = new ErrorHandlerProperties();
        properties.setMessageLocalization(false);
        RestExceptionHandler handler = new RestExceptionHandler(
                new StaticMessageSource(), properties, catalog, publisher);

        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/orders/42");
        request.setAttribute(HandlerMapping.BEST_MATCHING_PATTERN_ATTRIBUTE, "/api/orders/{id}");
        ResponseEntity<Object> response = handler.handleResourceNotFound(
                new ResourceNotFoundException("Order 42 not found"),
                new ServletWebRequest(request)
        );

        ProblemDetail body = (ProblemDetail) response.getBody();
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(body.getProperties())
                .containsEntry("code", "business.resource.not-found")
                .containsEntry("severity", "MEDIUM")
                .containsEntry("retryable", false);

        Counter counter = registry.find("app.errors.total")
                .tags(
                        "error_code", "business.resource.not-found",
                        "http_status", "404",
                        "route", "/api/orders/{id}",
                        "method", "GET",
                        "severity", "MEDIUM",
                        "retryable", "false"
                )
                .counter();
        assertThat(counter).isNotNull();
        assertThat(counter.count()).isEqualTo(1.0d);
    }

    @Test
    void defaultCatalogContainsHandlerCodes() {
        assertThat(DefaultErrorCatalog.create().codes())
                .contains("validation.failed", "business.conflict", "system.internal-error");
    }

    @Test
    void supportFallsBackWhenCodeIsUnknownAndPublisherIsMissing() {
        HandledErrorSupport support = new HandledErrorSupport(DefaultErrorCatalog.create(), null);
        ProblemDetail problem = ProblemDetail.forStatus(HttpStatus.CONFLICT);

        assertThat(support.resolveStatus("missing.code", HttpStatus.CONFLICT)).isEqualTo(HttpStatus.CONFLICT);
        support.enrich(problem, "missing.code");
        support.publish("missing.code", 409, mock(WebRequest.class), null);

        assertThat(problem.getProperties()).isNull();
    }

    @Test
    void supportPublishesUnknownMetadataForNonServletRequests() {
        SimpleMeterRegistry registry = new SimpleMeterRegistry();
        ErrorObservationPublisher publisher = new ErrorObservationPublisher(registry, new ErrorObservabilityProperties());
        HandledErrorSupport support = new HandledErrorSupport(DefaultErrorCatalog.create(), publisher);

        support.publish("missing.code", 500, mock(WebRequest.class), new IllegalStateException("boom"));

        Counter counter = registry.find("app.errors.total")
                .tags(
                        "error_code", "missing.code",
                        "http_status", "500",
                        "route", "unknown",
                        "method", "unknown",
                        "severity", "unknown",
                        "retryable", "false"
                )
                .counter();
        assertThat(counter).isNotNull();
    }

    @Test
    void supportFallsBackToUriWhenRoutePatternIsBlank() {
        SimpleMeterRegistry registry = new SimpleMeterRegistry();
        ErrorObservationPublisher publisher = new ErrorObservationPublisher(registry, new ErrorObservabilityProperties());
        HandledErrorSupport support = new HandledErrorSupport(DefaultErrorCatalog.create(), publisher);
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/orders");
        request.setAttribute(HandlerMapping.BEST_MATCHING_PATTERN_ATTRIBUTE, " ");

        support.publish("business.conflict", 409, new ServletWebRequest(request), null);

        Counter counter = registry.find("app.errors.total")
                .tags("route", "/api/orders", "method", "POST", "retryable", "false")
                .counter();
        assertThat(counter).isNotNull();
    }

    @Test
    void supportUsesUnknownWhenMethodAndUriAreBlank() {
        SimpleMeterRegistry registry = new SimpleMeterRegistry();
        ErrorObservationPublisher publisher = new ErrorObservationPublisher(registry, new ErrorObservabilityProperties());
        HandledErrorSupport support = new HandledErrorSupport(DefaultErrorCatalog.create(), publisher);
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setMethod(" ");
        request.setRequestURI("");

        support.publish("business.too-many-requests", 429, new ServletWebRequest(request), null);

        Counter counter = registry.find("app.errors.total")
                .tags("route", "unknown", "method", "unknown", "retryable", "true")
                .counter();
        assertThat(counter).isNotNull();
    }
}
