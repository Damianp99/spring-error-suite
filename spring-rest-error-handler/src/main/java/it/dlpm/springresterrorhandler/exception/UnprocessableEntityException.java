package it.dlpm.springresterrorhandler.exception;

import org.springframework.http.HttpStatus;

/**
 * Exception for semantically invalid requests (422 Unprocessable Entity).
 * Use when the request is well-formed but cannot be processed due to business rules or semantic errors.
 */
public class UnprocessableEntityException extends BusinessException {

    /**
     * Creates an exception for semantically invalid requests.
     *
     * @param message the detail message
     */
    public UnprocessableEntityException(String message) {
        super(message);
    }

    /**
     * Creates an exception for semantically invalid requests with a cause.
     *
     * @param message the detail message
     * @param cause the underlying cause
     */
    public UnprocessableEntityException(String message, Throwable cause) {
        super(message, cause);
    }

    @Override
    public HttpStatus getStatus() {
        return HttpStatus.UNPROCESSABLE_ENTITY;
    }

    /**
     * Returns the stable application code for semantically invalid requests.
     *
     * @return {@code business.unprocessable-entity}
     */
    @Override
    public String getCode() {
        return "business.unprocessable-entity";
    }
}
