package it.dlpm.springresterrorhandler.exception;

import org.springframework.http.HttpStatus;

/**
 * Exception for rate limiting (429 Too Many Requests).
 * Use when the client has sent too many requests in a given time window.
 */
public class TooManyRequestsException extends BusinessException {

    /**
     * Creates a rate-limit exception with a detail message.
     *
     * @param message the detail message
     */
    public TooManyRequestsException(String message) {
        super(message);
    }

    /**
     * Creates a rate-limit exception with a detail message and cause.
     *
     * @param message the detail message
     * @param cause the underlying cause
     */
    public TooManyRequestsException(String message, Throwable cause) {
        super(message, cause);
    }

    @Override
    public HttpStatus getStatus() {
        return HttpStatus.TOO_MANY_REQUESTS;
    }

    /**
     * Returns the stable application code for rate limiting.
     *
     * @return {@code business.too-many-requests}
     */
    @Override
    public String getCode() {
        return "business.too-many-requests";
    }
}
