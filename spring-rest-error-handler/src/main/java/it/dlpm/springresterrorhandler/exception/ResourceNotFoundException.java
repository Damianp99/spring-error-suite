package it.dlpm.springresterrorhandler.exception;

import org.springframework.http.HttpStatus;

/**
 * Exception thrown when a requested resource cannot be found.
 * This exception is typically used to indicate that a resource with a specific identifier
 * does not exist in the system.
 */
public class ResourceNotFoundException extends BusinessException {

    /**
     * Constructs a new ResourceNotFoundException with the specified detail message.
     *
     * @param message the detail message (which is saved for later retrieval by the getMessage() method)
     */
    public ResourceNotFoundException(String message) {
        super(message);
    }

    /**
     * Constructs a new ResourceNotFoundException with the specified detail message and cause.
     *
     * @param message the detail message (which is saved for later retrieval by the getMessage() method)
     * @param cause the cause (which is saved for later retrieval by the getCause() method)
     */
    public ResourceNotFoundException(String message, Throwable cause) {
        super(message, cause);
    }

    /**
     * Returns the HTTP status code for this exception.
     * 
     * @return HttpStatus.NOT_FOUND (404)
     */
    @Override
    public HttpStatus getStatus() {
        return HttpStatus.NOT_FOUND;
    }

    /**
     * Returns the stable application code for missing resources.
     *
     * @return {@code business.resource.not-found}
     */
    @Override
    public String getCode() {
        return "business.resource.not-found";
    }
}
