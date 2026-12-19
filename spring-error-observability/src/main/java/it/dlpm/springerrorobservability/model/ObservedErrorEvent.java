package it.dlpm.springerrorobservability.model;

/**
 * Canonical event model for publishing handled errors to metrics and tracing systems.
 *
 * @param errorCode stable application code
 * @param httpStatus response status
 * @param route route template (for example /customers/{id})
 * @param method HTTP method
 * @param severity severity string (for example HIGH, CRITICAL)
 * @param retryable whether a retry may resolve the error
 */
public record ObservedErrorEvent(
        String errorCode,
        int httpStatus,
        String route,
        String method,
        String severity,
        boolean retryable
) {
}
