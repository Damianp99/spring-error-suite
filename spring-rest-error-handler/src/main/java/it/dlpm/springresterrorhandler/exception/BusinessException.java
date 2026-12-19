package it.dlpm.springresterrorhandler.exception;

import org.springframework.http.HttpStatus;

/**
 * Abstract base class for all business-related exceptions.
 * Provides a common structure for business exceptions with associated HTTP status codes.
 * This allows for consistent error handling across the application.
 */
public abstract class BusinessException extends RuntimeException {

    /**
     * Default application code used when a specific business exception does not override it.
     */
    public static final String DEFAULT_CODE = "business.generic";
    
    /**
     * Returns the HTTP status code that should be associated with this exception.
     * Implementing classes should override this method to provide the appropriate status code.
     * 
     * @return the HTTP status code for this exception
     */
    public abstract HttpStatus getStatus();

    /**
     * Returns the stable application code exposed in the ProblemDetail payload.
     * Subclasses can override this to provide a more specific code while keeping backward compatibility.
     *
     * @return the application error code
     */
    public String getCode() {
        return DEFAULT_CODE;
    }
    
    /**
     * Constructs a new business exception with the specified detail message.
     *
     * @param message the detail message (which is saved for later retrieval by the getMessage() method)
     */
    public BusinessException(String message) {
        super(message);
    }
    
    /**
     * Constructs a new business exception with the specified detail message and cause.
     *
     * @param message the detail message (which is saved for later retrieval by the getMessage() method)
     * @param cause the cause (which is saved for later retrieval by the getCause() method)
     */
    public BusinessException(String message, Throwable cause) {
        super(message, cause);
    }
}