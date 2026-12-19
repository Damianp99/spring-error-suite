package it.dlpm.springresterrorhandler.observe;

import it.dlpm.springerrorcatalog.core.ErrorCatalog;
import it.dlpm.springerrorcatalog.model.ErrorCatalogEntry;
import it.dlpm.springerrorobservability.model.ObservedErrorEvent;
import it.dlpm.springerrorobservability.service.ErrorObservationPublisher;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.context.request.ServletWebRequest;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.HandlerMapping;

/**
 * Resolves catalog metadata for a handled error and optionally publishes it to metrics and tracing.
 */
public final class HandledErrorSupport {

    private static final String UNKNOWN = "unknown";

    private final ErrorCatalog catalog;
    private final ErrorObservationPublisher publisher;

    /**
     * Creates support with a catalog and an optional publisher.
     *
     * @param catalog error catalog, required
     * @param publisher observability publisher, or {@code null} when metrics are unavailable
     */
    public HandledErrorSupport(ErrorCatalog catalog, ErrorObservationPublisher publisher) {
        this.catalog = catalog;
        this.publisher = publisher;
    }

    /**
     * Resolves the HTTP status for a code, falling back when the catalog has no entry.
     *
     * @param code stable error code
     * @param fallback status used when the code is unknown
     * @return resolved status
     */
    public HttpStatus resolveStatus(String code, HttpStatus fallback) {
        return catalog.findByCode(code)
                .map(ErrorCatalogEntry::status)
                .orElse(fallback);
    }

    /**
     * Adds catalog severity and retryable flags to the problem payload.
     *
     * @param problem problem detail to enrich
     * @param code stable error code
     */
    public void enrich(ProblemDetail problem, String code) {
        catalog.findByCode(code).ifPresent(entry -> {
            problem.setProperty("severity", entry.severity().name());
            problem.setProperty("retryable", entry.retryable());
        });
    }

    /**
     * Publishes the handled error when a publisher is available.
     *
     * @param code stable error code
     * @param status HTTP status
     * @param request current request
     * @param throwable original exception
     */
    public void publish(String code, int status, WebRequest request, Throwable throwable) {
        if (publisher == null) {
            return;
        }
        ErrorCatalogEntry entry = catalog.findByCode(code).orElse(null);
        String severity = entry != null ? entry.severity().name() : UNKNOWN;
        boolean retryable = entry != null && entry.retryable();
        publisher.publish(
                new ObservedErrorEvent(code, status, route(request), method(request), severity, retryable),
                throwable
        );
    }

    private static String method(WebRequest request) {
        if (request instanceof ServletWebRequest servletWebRequest) {
            String method = servletWebRequest.getRequest().getMethod();
            return method == null || method.isBlank() ? UNKNOWN : method;
        }
        return UNKNOWN;
    }

    private static String route(WebRequest request) {
        if (request instanceof ServletWebRequest servletWebRequest) {
            HttpServletRequest httpRequest = servletWebRequest.getRequest();
            Object pattern = httpRequest.getAttribute(HandlerMapping.BEST_MATCHING_PATTERN_ATTRIBUTE);
            if (pattern != null && !pattern.toString().isBlank()) {
                return pattern.toString();
            }
            String uri = httpRequest.getRequestURI();
            return uri == null || uri.isBlank() ? UNKNOWN : uri;
        }
        return UNKNOWN;
    }
}
