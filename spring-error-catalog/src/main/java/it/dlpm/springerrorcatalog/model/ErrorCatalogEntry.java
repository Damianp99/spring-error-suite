package it.dlpm.springerrorcatalog.model;

import org.springframework.http.HttpStatus;

import java.util.Objects;

/**
 * Immutable metadata for one application error code.
 *
 * @param code           stable application error code
 * @param status         HTTP status associated with the code
 * @param defaultMessage default message when localization is not available
 * @param severity       severity level used for prioritization
 * @param retryable      whether a retry can resolve the failure in typical scenarios
 */
public record ErrorCatalogEntry(
        String code,
        HttpStatus status,
        String defaultMessage,
        ErrorSeverity severity,
        boolean retryable
) {

    /**
     * Creates a validated catalog entry.
     */
    public ErrorCatalogEntry {
        if (code == null || code.isBlank()) {
            throw new IllegalArgumentException("code must not be blank");
        }
        Objects.requireNonNull(status, "status must not be null");
        if (defaultMessage == null || defaultMessage.isBlank()) {
            throw new IllegalArgumentException("defaultMessage must not be blank");
        }
        Objects.requireNonNull(severity, "severity must not be null");
    }
}
