package it.dlpm.springresterrorhandler.exception;

import org.springframework.http.HttpStatus;

/**
 * Exception for conflict situations (409 Conflict).
 * Use when a request conflicts with the current state of the resource (e.g. duplicate key, version conflict).
 */
public class ConflictException extends BusinessException {

    /**
     * Creates a conflict exception with a detail message.
     *
     * @param message the detail message
     */
    public ConflictException(String message) {
        super(message);
    }

    /**
     * Creates a conflict exception with a detail message and cause.
     *
     * @param message the detail message
     * @param cause the underlying cause
     */
    public ConflictException(String message, Throwable cause) {
        super(message, cause);
    }

    @Override
    public HttpStatus getStatus() {
        return HttpStatus.CONFLICT;
    }

    /**
     * Returns the stable application code for conflicts.
     *
     * @return {@code business.conflict}
     */
    @Override
    public String getCode() {
        return "business.conflict";
    }
}
