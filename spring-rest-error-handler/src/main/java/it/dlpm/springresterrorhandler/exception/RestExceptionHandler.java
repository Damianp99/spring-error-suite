package it.dlpm.springresterrorhandler.exception;

import it.dlpm.springerrorcatalog.core.DefaultErrorCatalog;
import it.dlpm.springerrorcatalog.core.ErrorCatalog;
import it.dlpm.springerrorobservability.service.ErrorObservationPublisher;
import it.dlpm.springresterrorhandler.autoconfigure.ErrorHandlerProperties;
import it.dlpm.springresterrorhandler.model.ProblemFactory;
import it.dlpm.springresterrorhandler.observe.HandledErrorSupport;
import jakarta.persistence.EntityNotFoundException;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.MessageSource;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.http.*;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.http.converter.HttpMessageNotWritableException;
import org.springframework.util.CollectionUtils;
import org.springframework.validation.FieldError;
import org.springframework.web.HttpMediaTypeNotAcceptableException;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingPathVariableException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.servlet.NoHandlerFoundException;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Global exception handler for REST APIs.
 * <p>
 * This class extends {@link ResponseEntityExceptionHandler} to provide centralized exception handling
 * for Spring MVC exceptions, as well as custom business exceptions. It generates standardized
 * {@link ProblemDetail} responses.
 * </p>
 */
@ControllerAdvice
public class RestExceptionHandler extends ResponseEntityExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(RestExceptionHandler.class);

    private final MessageSource messageSource;
    private final ErrorHandlerProperties properties;
    private final HandledErrorSupport support;

    /**
     * Constructor for RestExceptionHandler using the default catalog and no metrics publisher.
     *
     * @param messageSource the message source for localization
     * @param properties    the configuration properties
     */
    public RestExceptionHandler(MessageSource messageSource, ErrorHandlerProperties properties) {
        this(messageSource, properties, DefaultErrorCatalog.create(), (ErrorObservationPublisher) null);
    }

    /**
     * Constructor used by auto-configuration.
     *
     * @param messageSource the message source for localization
     * @param properties    the configuration properties
     * @param catalog       shared error catalog
     * @param publisher     optional observability publisher
     */
    @Autowired
    public RestExceptionHandler(MessageSource messageSource,
                                ErrorHandlerProperties properties,
                                ErrorCatalog catalog,
                                ObjectProvider<ErrorObservationPublisher> publisher) {
        this(messageSource, properties, catalog, publisher.getIfAvailable());
    }

    /**
     * Constructor for RestExceptionHandler.
     *
     * @param messageSource the message source for localization
     * @param properties    the configuration properties
     * @param catalog       shared error catalog
     * @param publisher     observability publisher, or {@code null} when metrics are unavailable
     */
    public RestExceptionHandler(MessageSource messageSource,
                                ErrorHandlerProperties properties,
                                ErrorCatalog catalog,
                                ErrorObservationPublisher publisher) {
        this.messageSource = messageSource;
        this.properties = properties;
        this.support = new HandledErrorSupport(catalog, publisher);
    }

    @Override
    protected ResponseEntity<Object> handleExceptionInternal(Exception ex, Object body,
                                                            HttpHeaders headers, HttpStatusCode status,
                                                            WebRequest request) {
        HttpStatusCode resolved = status;
        if (body instanceof ProblemDetail problem && problem.getStatus() > 0) {
            resolved = HttpStatusCode.valueOf(problem.getStatus());
        }
        logIfConfigured(ex, resolved);
        return super.handleExceptionInternal(ex, body, headers, resolved, request);
    }

    /**
     * Handles validation errors when method arguments are not valid (e.g., @Valid failure).
     *
     * @param ex      the exception
     * @param headers the headers
     * @param status  the status code
     * @param request the web request
     * @return a response entity with problem details and a list of validation errors
     */
    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(MethodArgumentNotValidException ex,
                                                                  HttpHeaders headers,
                                                                  HttpStatusCode status,
                                                                  WebRequest request) {
        ProblemDetail problem = createProblemFromKeys(HttpStatus.BAD_REQUEST,
                "error.validation.title", "Validation failed",
                "error.validation.detail", "One or more fields are invalid",
                "validation.failed", request, ex);
        List<Map<String, Object>> errors = ex.getBindingResult().getFieldErrors()
                .stream()
                .map(this::toValidationError)
                .toList();
        if (!errors.isEmpty()) {
            problem.setProperty("errors", errors);
        }
        return handleExceptionInternal(ex, problem, headers, status, request);
    }

    /**
     * Handles constraint violation exceptions (e.g., from Jakarta Bean Validation).
     *
     * @param ex      the exception
     * @param request the web request
     * @return a response entity with problem details and a list of validation errors
     */
    @ExceptionHandler(ConstraintViolationException.class)
    protected ResponseEntity<Object> handleConstraintViolation(ConstraintViolationException ex, WebRequest request) {
        ProblemDetail problem = createProblemFromKeys(HttpStatus.BAD_REQUEST,
                "error.constraint.title", "Constraint violation",
                "error.constraint.detail", "Request parameters failed validation",
                "constraint.violation", request, ex);
        List<Map<String, Object>> errors = ex.getConstraintViolations().stream()
                .map(this::toValidationError)
                .toList();
        if (!errors.isEmpty()) {
            problem.setProperty("errors", errors);
        }
        logIfConfigured(ex, HttpStatusCode.valueOf(problem.getStatus()));
        return ResponseEntity.status(problem.getStatus()).body(problem);
    }

    /**
     * Handles missing servlet request parameters.
     *
     * @param ex      the exception
     * @param headers the headers
     * @param status  the status code
     * @param request the web request
     * @return a response entity with missing parameter details
     */
    @Override
    protected ResponseEntity<Object> handleMissingServletRequestParameter(MissingServletRequestParameterException ex,
                                                                          HttpHeaders headers,
                                                                          HttpStatusCode status,
                                                                          WebRequest request) {
        String detail = String.format(resolveMessage("error.missing-parameter.detail", "Parameter '%s' is required"), ex.getParameterName());
        ProblemDetail problem = createProblem(HttpStatus.BAD_REQUEST,
                resolveMessage("error.missing-parameter.title", "Missing parameter"), detail,
                "request.parameter.missing", request, ex);
        return handleExceptionInternal(ex, problem, headers, status, request);
    }

    /**
     * Handles missing path variables.
     *
     * @param ex      the exception
     * @param headers the headers
     * @param status  the status code
     * @param request the web request
     * @return a response entity with missing path variable details
     */
    @Override
    protected ResponseEntity<Object> handleMissingPathVariable(MissingPathVariableException ex,
                                                               HttpHeaders headers,
                                                               HttpStatusCode status,
                                                               WebRequest request) {
        String detail = String.format(resolveMessage("error.missing-path.detail", "Path variable '%s' is required"), ex.getVariableName());
        ProblemDetail problem = createProblem(HttpStatus.BAD_REQUEST,
                resolveMessage("error.missing-path.title", "Missing path variable"), detail,
                "request.path-variable.missing", request, ex);
        return handleExceptionInternal(ex, problem, headers, status, request);
    }

    /**
     * Handles unsupported HTTP methods.
     *
     * @param ex      the exception
     * @param headers the headers
     * @param status  the status code
     * @param request the web request
     * @return a response entity with allowed methods
     */
    @Override
    protected ResponseEntity<Object> handleHttpRequestMethodNotSupported(HttpRequestMethodNotSupportedException ex,
                                                                         HttpHeaders headers,
                                                                         HttpStatusCode status,
                                                                         WebRequest request) {
        ProblemDetail problem = createProblemFromKeys(HttpStatus.METHOD_NOT_ALLOWED,
                "error.method-not-supported.title", "Method not allowed",
                "error.method-not-supported.detail", "HTTP method not supported",
                "request.method.not-supported", request, ex);
        if (!CollectionUtils.isEmpty(ex.getSupportedHttpMethods())) {
            problem.setProperty("allowedMethods",
                    ex.getSupportedHttpMethods().stream().map(HttpMethod::name).toList());
        }
        return handleExceptionInternal(ex, problem, headers, status, request);
    }

    /**
     * Handles unsupported media types (Content-Type).
     *
     * @param ex      the exception
     * @param headers the headers
     * @param status  the status code
     * @param request the web request
     * @return a response entity with supported media types
     */
    @Override
    protected ResponseEntity<Object> handleHttpMediaTypeNotSupported(HttpMediaTypeNotSupportedException ex,
                                                                     HttpHeaders headers,
                                                                     HttpStatusCode status,
                                                                     WebRequest request) {
        ProblemDetail problem = createProblemFromKeys(HttpStatus.UNSUPPORTED_MEDIA_TYPE,
                "error.media-type-not-supported.title", "Unsupported media type",
                "error.media-type-not-supported.detail", "Content type is not supported",
                "request.media-type.not-supported", request, ex);
        problem.setProperty("supported", ex.getSupportedMediaTypes());
        return handleExceptionInternal(ex, problem, headers, status, request);
    }

    /**
     * Handles not acceptable media types (Accept).
     *
     * @param ex      the exception
     * @param headers the headers
     * @param status  the status code
     * @param request the web request
     * @return a response entity with supported media types
     */
    @Override
    protected ResponseEntity<Object> handleHttpMediaTypeNotAcceptable(HttpMediaTypeNotAcceptableException ex,
                                                                      HttpHeaders headers,
                                                                      HttpStatusCode status,
                                                                      WebRequest request) {
        ProblemDetail problem = createProblemFromKeys(HttpStatus.NOT_ACCEPTABLE,
                "error.media-type-not-acceptable.title", "Not acceptable",
                "error.media-type-not-acceptable.detail", "Requested media type is not acceptable",
                "request.media-type.not-acceptable", request, ex);
        problem.setProperty("supported", ex.getSupportedMediaTypes());
        return handleExceptionInternal(ex, problem, headers, status, request);
    }

    /**
     * Handles unreadable HTTP messages (e.g., malformed JSON).
     *
     * @param ex      the exception
     * @param headers the headers
     * @param status  the status code
     * @param request the web request
     * @return a response entity with error details
     */
    @Override
    protected ResponseEntity<Object> handleHttpMessageNotReadable(HttpMessageNotReadableException ex,
                                                                  HttpHeaders headers,
                                                                  HttpStatusCode status,
                                                                  WebRequest request) {
        ProblemDetail problem = createProblemFromKeys(HttpStatus.BAD_REQUEST,
                "error.message-not-readable.title", "Malformed JSON request",
                "error.message-not-readable.detail", "Request body could not be read",
                "request.body.invalid", request, ex);
        return handleExceptionInternal(ex, problem, headers, status, request);
    }

    /**
     * Handles errors when writing the HTTP response.
     *
     * @param ex      the exception
     * @param headers the headers
     * @param status  the status code
     * @param request the web request
     * @return a response entity with error details
     */
    @Override
    protected ResponseEntity<Object> handleHttpMessageNotWritable(HttpMessageNotWritableException ex,
                                                                  HttpHeaders headers,
                                                                  HttpStatusCode status,
                                                                  WebRequest request) {
        ProblemDetail problem = createProblemFromKeys(HttpStatus.INTERNAL_SERVER_ERROR,
                "error.message-not-writable.title", "Response write error",
                "error.message-not-writable.detail", "Failed to serialize response",
                "response.write.failure", request, ex);
        return handleExceptionInternal(ex, problem, headers, status, request);
    }

    /**
     * Handles upload size exceeded (e.g. multipart file too large). Returns 413 Payload Too Large.
     *
     * @param ex      the exception
     * @param headers the response headers
     * @param status  the status code
     * @param request the web request
     * @return a response entity with 413 status
     */
    @Override
    protected ResponseEntity<Object> handleMaxUploadSizeExceededException(MaxUploadSizeExceededException ex,
                                                                          HttpHeaders headers,
                                                                          HttpStatusCode status,
                                                                          WebRequest request) {
        ProblemDetail problem = createProblemFromKeys(HttpStatus.PAYLOAD_TOO_LARGE,
                "error.upload-too-large.title", "Upload size exceeded",
                "error.upload-too-large.detail", "The request size exceeds the maximum allowed",
                "request.upload.too-large", request, ex);
        return handleExceptionInternal(ex, problem, headers, status, request);
    }

    /**
     * Handles cases where no handler is found for the request.
     *
     * @param ex      the exception
     * @param headers the headers
     * @param status  the status code
     * @param request the web request
     * @return a response entity with not found details
     */
    @Override
    protected ResponseEntity<Object> handleNoHandlerFoundException(NoHandlerFoundException ex,
                                                                   HttpHeaders headers,
                                                                   HttpStatusCode status,
                                                                   WebRequest request) {
        ProblemDetail problem = createProblemFromKeys(HttpStatus.NOT_FOUND,
                "error.not-found.title", "Resource not found",
                "error.not-found.detail", "The requested resource was not found",
                "request.resource.not-found", request, ex);
        return handleExceptionInternal(ex, problem, headers, status, request);
    }

    /**
     * Handles type mismatch exceptions (e.g., method argument type conversion failure).
     *
     * @param ex      the exception
     * @param request the web request
     * @return a response entity with type mismatch details
     */
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    protected ResponseEntity<Object> handleTypeMismatch(MethodArgumentTypeMismatchException ex, WebRequest request) {
        String detail = String.format(resolveMessage("error.type-mismatch.detail", "Parameter '%s' could not be converted"), ex.getName());
        ProblemDetail problem = createProblem(HttpStatus.BAD_REQUEST,
                resolveMessage("error.type-mismatch.title", "Type mismatch"), detail,
                "request.parameter.type-mismatch", request, ex);
        logIfConfigured(ex, HttpStatusCode.valueOf(problem.getStatus()));
        return ResponseEntity.status(problem.getStatus()).body(problem);
    }

    /**
     * Handles {@link ResourceNotFoundException}.
     *
     * @param ex      the exception
     * @param request the web request
     * @return a response entity with 404 status
     */
    @ExceptionHandler(ResourceNotFoundException.class)
    protected ResponseEntity<Object> handleResourceNotFound(ResourceNotFoundException ex, WebRequest request) {
        return handleMissingResource(request, ex, ex.getMessage(), ex.getCode());
    }

    /**
     * Handles JPA {@link EntityNotFoundException} as a missing resource (404) using the same
     * payload shape and application code as {@link ResourceNotFoundException}.
     *
     * @param ex      the exception
     * @param request the web request
     * @return a response entity with 404 status
     */
    @ExceptionHandler(EntityNotFoundException.class)
    protected ResponseEntity<Object> handleEntityNotFound(EntityNotFoundException ex, WebRequest request) {
        String detail = ex.getMessage() != null
                ? ex.getMessage()
                : resolveMessage("error.not-found.detail", "The requested resource was not found");
        return handleMissingResource(request, ex, detail, "business.resource.not-found");
    }

    /**
     * Handles generic {@link BusinessException}.
     *
     * @param ex      the exception
     * @param request the web request
     * @return a response entity with the status code defined in the exception
     */
    @ExceptionHandler(BusinessException.class)
    protected ResponseEntity<Object> handleBusinessException(BusinessException ex, WebRequest request) {
        HttpStatus status = ex.getStatus() != null ? ex.getStatus() : HttpStatus.CONFLICT;
        ProblemDetail problem = createProblem(status,
                resolveMessage("error.business.title", "Business rule violated"), ex.getMessage(),
                ex.getCode(), request, ex);
        logIfConfigured(ex, HttpStatusCode.valueOf(problem.getStatus()));
        return ResponseEntity.status(problem.getStatus()).body(problem);
    }

    /**
     * Handles {@link IllegalArgumentException}.
     *
     * @param ex      the exception
     * @param request the web request
     * @return a response entity with 400 status
     */
    @ExceptionHandler(IllegalArgumentException.class)
    protected ResponseEntity<Object> handleIllegalArgument(IllegalArgumentException ex, WebRequest request) {
        ProblemDetail problem = createProblem(HttpStatus.BAD_REQUEST,
                resolveMessage("error.illegal-argument.title", "Illegal argument"), ex.getMessage(),
                "system.illegal-argument", request, ex);
        logIfConfigured(ex, HttpStatusCode.valueOf(problem.getStatus()));
        return ResponseEntity.status(problem.getStatus()).body(problem);
    }

    /**
     * Handles {@link IllegalStateException}.
     *
     * @param ex      the exception
     * @param request the web request
     * @return a response entity with 500 status
     */
    @ExceptionHandler(IllegalStateException.class)
    protected ResponseEntity<Object> handleIllegalState(IllegalStateException ex, WebRequest request) {
        ProblemDetail problem = createProblem(HttpStatus.INTERNAL_SERVER_ERROR,
                resolveMessage("error.illegal-state.title", "Illegal state"), ex.getMessage(),
                "system.illegal-state", request, ex);
        logIfConfigured(ex, HttpStatusCode.valueOf(problem.getStatus()));
        return ResponseEntity.status(problem.getStatus()).body(problem);
    }

    /**
     * Handles {@link NullPointerException}.
     *
     * @param ex      the exception
     * @param request the web request
     * @return a response entity with 500 status
     */
    @ExceptionHandler(NullPointerException.class)
    protected ResponseEntity<Object> handleNullPointer(NullPointerException ex, WebRequest request) {
        ProblemDetail problem = createProblemFromKeys(HttpStatus.INTERNAL_SERVER_ERROR,
                "error.null-pointer.title", "Null pointer encountered",
                "error.null-pointer.detail", "An unexpected null value was encountered",
                "system.null-pointer", request, ex);
        logIfConfigured(ex, HttpStatusCode.valueOf(problem.getStatus()));
        return ResponseEntity.status(problem.getStatus()).body(problem);
    }

    /**
     * Fallback handler for all other exceptions.
     *
     * @param ex      the exception
     * @param request the web request
     * @return a response entity with 500 status
     */
    @ExceptionHandler(Exception.class)
    protected ResponseEntity<Object> handleAll(Exception ex, WebRequest request) {
        String detailMessage = properties.isExposeInternalDetail() && ex.getMessage() != null
                ? ex.getMessage()
                : resolveMessage("error.internal.detail", "An unexpected error occurred");
        ProblemDetail problem = createProblem(HttpStatus.INTERNAL_SERVER_ERROR,
                resolveMessage("error.internal.title", "Internal server error"), detailMessage,
                "system.internal-error", request, ex);
        logIfConfigured(ex, HttpStatusCode.valueOf(problem.getStatus()));
        return ResponseEntity.status(problem.getStatus()).body(problem);
    }

    /**
     * Converts a {@link FieldError} to a map suitable for the response.
     *
     * @param error the field error
     * @return a map containing error details
     */
    private Map<String, Object> toValidationError(FieldError error) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("field", error.getField());
        map.put("object", error.getObjectName());
        map.put("rejectedValue", error.getRejectedValue());
        map.put("message", error.getDefaultMessage());
        return map;
    }

    /**
     * Converts a {@link ConstraintViolation} to a map suitable for the response.
     *
     * @param violation the constraint violation
     * @return a map containing violation details
     */
    private Map<String, Object> toValidationError(ConstraintViolation<?> violation) {
        Map<String, Object> map = new LinkedHashMap<>();
        String field = violation.getPropertyPath() != null ? violation.getPropertyPath().toString() : "";
        Class<?> rootBeanClass = violation.getRootBeanClass();
        String object = rootBeanClass != null ? rootBeanClass.getSimpleName() : "";
        map.put("field", field);
        map.put("object", object);
        map.put("rejectedValue", violation.getInvalidValue());
        map.put("message", violation.getMessage());
        return map;
    }

    /**
     * Builds a problem detail with pre-resolved title and detail. Single point of call to {@link ProblemFactory}.
     */
    private ProblemDetail createProblem(HttpStatus status, String title, String detail, String code,
                                         WebRequest request, Throwable ex) {
        HttpStatus resolved = support.resolveStatus(code, status);
        ProblemDetail problem = ProblemFactory.create(resolved, title, detail, code, request, properties, ex);
        support.enrich(problem, code);
        support.publish(code, resolved.value(), request, ex);
        return problem;
    }

    /**
     * Builds a problem detail resolving title and detail from message keys. Use when no format is needed.
     */
    private ProblemDetail createProblemFromKeys(HttpStatus status,
                                                String titleKey, String defaultTitle,
                                                String detailKey, String defaultDetail,
                                                String code, WebRequest request, Throwable ex) {
        return createProblem(status,
                resolveMessage(titleKey, defaultTitle),
                resolveMessage(detailKey, defaultDetail),
                code, request, ex);
    }

    /**
     * Creates and returns the canonical 404 payload for "resource missing" scenarios.
     */
    private ResponseEntity<Object> handleMissingResource(WebRequest request, Throwable ex, String detail, String code) {
        ProblemDetail problem = createProblem(HttpStatus.NOT_FOUND,
                resolveMessage("error.not-found.title", "Resource not found"), detail,
                code, request, ex);
        logIfConfigured(ex, HttpStatusCode.valueOf(problem.getStatus()));
        return ResponseEntity.status(problem.getStatus()).body(problem);
    }

    /**
     * Logs the exception at the configured level when {@link ErrorHandlerProperties#getLoggingLevel()} is not OFF.
     *
     * @param ex     the exception
     * @param status the HTTP status of the response
     */
    private void logIfConfigured(Throwable ex, HttpStatusCode status) {
        ErrorHandlerProperties.LoggingLevel level = properties.getLoggingLevel();
        if (level == ErrorHandlerProperties.LoggingLevel.OFF) {
            return;
        }
        String msg = "Handled exception [%s] %s -> %d".formatted(ex.getClass().getSimpleName(), ex.getMessage(), status.value());
        switch (level) {
            case ERROR -> log.error(msg, ex);
            case WARN -> log.warn(msg, ex);
            case DEBUG -> log.debug(msg, ex);
            default -> { }
        }
    }

    /**
     * Resolves a message using the {@link MessageSource} if localization is enabled.
     *
     * @param code           the message code
     * @param defaultMessage the default message to return if the code is not found or localization is disabled
     * @return the resolved message
     */
    private String resolveMessage(String code, String defaultMessage) {
        if (!properties.isMessageLocalization()) {
            return defaultMessage;
        }
        Locale locale = LocaleContextHolder.getLocale();
        return messageSource.getMessage(code, new Object[]{}, defaultMessage, locale);
    }
}
