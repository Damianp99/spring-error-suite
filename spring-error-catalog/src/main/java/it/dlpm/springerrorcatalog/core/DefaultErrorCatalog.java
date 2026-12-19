package it.dlpm.springerrorcatalog.core;

import it.dlpm.springerrorcatalog.model.ErrorCatalogEntry;
import it.dlpm.springerrorcatalog.model.ErrorSeverity;
import org.springframework.http.HttpStatus;

import java.util.List;

/**
 * Built-in catalog entries shared by the REST handler and observability publisher.
 */
public final class DefaultErrorCatalog {

    private DefaultErrorCatalog() {
    }

    /**
     * Returns the default in-memory catalog used when the application does not override entries.
     *
     * @return immutable catalog with the suite defaults
     */
    public static MapBackedErrorCatalog create() {
        return new MapBackedErrorCatalog(entries());
    }

    /**
     * Returns the default catalog entries.
     *
     * @return default entries
     */
    public static List<ErrorCatalogEntry> entries() {
        return List.of(
                entry("validation.failed", HttpStatus.BAD_REQUEST, "One or more fields are invalid", ErrorSeverity.LOW, false),
                entry("constraint.violation", HttpStatus.BAD_REQUEST, "Request parameters failed validation", ErrorSeverity.LOW, false),
                entry("request.parameter.missing", HttpStatus.BAD_REQUEST, "A required request parameter is missing", ErrorSeverity.LOW, false),
                entry("request.path-variable.missing", HttpStatus.BAD_REQUEST, "A required path variable is missing", ErrorSeverity.LOW, false),
                entry("request.parameter.type-mismatch", HttpStatus.BAD_REQUEST, "A request parameter could not be converted", ErrorSeverity.LOW, false),
                entry("request.body.invalid", HttpStatus.BAD_REQUEST, "Request body could not be read", ErrorSeverity.LOW, false),
                entry("request.method.not-supported", HttpStatus.METHOD_NOT_ALLOWED, "HTTP method not supported", ErrorSeverity.LOW, false),
                entry("request.media-type.not-supported", HttpStatus.UNSUPPORTED_MEDIA_TYPE, "Content type is not supported", ErrorSeverity.LOW, false),
                entry("request.media-type.not-acceptable", HttpStatus.NOT_ACCEPTABLE, "Requested media type is not acceptable", ErrorSeverity.LOW, false),
                entry("request.upload.too-large", HttpStatus.PAYLOAD_TOO_LARGE, "The request size exceeds the maximum allowed", ErrorSeverity.LOW, false),
                entry("request.resource.not-found", HttpStatus.NOT_FOUND, "The requested resource was not found", ErrorSeverity.MEDIUM, false),
                entry("business.resource.not-found", HttpStatus.NOT_FOUND, "The requested resource was not found", ErrorSeverity.MEDIUM, false),
                entry("business.generic", HttpStatus.CONFLICT, "Business rule violated", ErrorSeverity.MEDIUM, false),
                entry("business.conflict", HttpStatus.CONFLICT, "The request conflicts with the current resource state", ErrorSeverity.MEDIUM, false),
                entry("business.unprocessable-entity", HttpStatus.UNPROCESSABLE_ENTITY, "The request is well-formed but cannot be processed", ErrorSeverity.MEDIUM, false),
                entry("business.too-many-requests", HttpStatus.TOO_MANY_REQUESTS, "Too many requests", ErrorSeverity.MEDIUM, true),
                entry("security.authentication.failed", HttpStatus.UNAUTHORIZED, "Authentication credentials were not accepted", ErrorSeverity.MEDIUM, false),
                entry("security.access.denied", HttpStatus.FORBIDDEN, "You do not have permission to access this resource", ErrorSeverity.MEDIUM, false),
                entry("system.illegal-argument", HttpStatus.BAD_REQUEST, "Illegal argument", ErrorSeverity.LOW, false),
                entry("system.illegal-state", HttpStatus.INTERNAL_SERVER_ERROR, "Illegal state", ErrorSeverity.HIGH, false),
                entry("system.null-pointer", HttpStatus.INTERNAL_SERVER_ERROR, "An unexpected null value was encountered", ErrorSeverity.HIGH, false),
                entry("system.internal-error", HttpStatus.INTERNAL_SERVER_ERROR, "An unexpected error occurred", ErrorSeverity.HIGH, false),
                entry("response.write.failure", HttpStatus.INTERNAL_SERVER_ERROR, "Failed to serialize response", ErrorSeverity.HIGH, false),
                entry("system.upstream-timeout", HttpStatus.GATEWAY_TIMEOUT, "Upstream service timeout", ErrorSeverity.HIGH, true)
        );
    }

    private static ErrorCatalogEntry entry(String code,
                                           HttpStatus status,
                                           String defaultMessage,
                                           ErrorSeverity severity,
                                           boolean retryable) {
        return new ErrorCatalogEntry(code, status, defaultMessage, severity, retryable);
    }
}
