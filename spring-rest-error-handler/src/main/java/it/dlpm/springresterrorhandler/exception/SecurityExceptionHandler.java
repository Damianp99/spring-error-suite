package it.dlpm.springresterrorhandler.exception;

import it.dlpm.springerrorcatalog.core.DefaultErrorCatalog;
import it.dlpm.springerrorcatalog.core.ErrorCatalog;
import it.dlpm.springerrorobservability.service.ErrorObservationPublisher;
import it.dlpm.springresterrorhandler.autoconfigure.ErrorHandlerProperties;
import it.dlpm.springresterrorhandler.model.ProblemFactory;
import it.dlpm.springresterrorhandler.observe.HandledErrorSupport;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.MessageSource;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.context.request.WebRequest;

import java.util.Locale;

/**
 * Exception handler for Spring Security exceptions.
 * <p>
 * This handler catches {@link AuthenticationException} and {@link AccessDeniedException} to provide
 * consistent {@link ProblemDetail} responses for security-related errors.
 * </p>
 */
@ControllerAdvice
public class SecurityExceptionHandler {

    private final ErrorHandlerProperties properties;
    private final MessageSource messageSource;
    private final HandledErrorSupport support;

    /**
     * Constructor using the default catalog and no metrics publisher.
     *
     * @param properties    the configuration properties for error handling
     * @param messageSource the message source for localization
     */
    public SecurityExceptionHandler(ErrorHandlerProperties properties, MessageSource messageSource) {
        this(properties, messageSource, DefaultErrorCatalog.create(), (ErrorObservationPublisher) null);
    }

    /**
     * Constructor used by auto-configuration.
     *
     * @param properties    the configuration properties for error handling
     * @param messageSource the message source for localization
     * @param catalog       shared error catalog
     * @param publisher     optional observability publisher
     */
    @Autowired
    public SecurityExceptionHandler(ErrorHandlerProperties properties,
                                    MessageSource messageSource,
                                    ErrorCatalog catalog,
                                    ObjectProvider<ErrorObservationPublisher> publisher) {
        this(properties, messageSource, catalog, publisher.getIfAvailable());
    }

    /**
     * Constructor for SecurityExceptionHandler.
     *
     * @param properties    the configuration properties for error handling
     * @param messageSource the message source for localization
     * @param catalog       shared error catalog
     * @param publisher     observability publisher, or {@code null} when metrics are unavailable
     */
    public SecurityExceptionHandler(ErrorHandlerProperties properties,
                                    MessageSource messageSource,
                                    ErrorCatalog catalog,
                                    ErrorObservationPublisher publisher) {
        this.properties = properties;
        this.messageSource = messageSource;
        this.support = new HandledErrorSupport(catalog, publisher);
    }

    /**
     * Handles authentication failures (401 Unauthorized).
     *
     * @param ex      the exception that occurred
     * @param request the current web request
     * @return a response entity containing the problem detail
     */
    @ExceptionHandler(AuthenticationException.class)
    public ResponseEntity<ProblemDetail> handleAuthenticationException(AuthenticationException ex, WebRequest request) {
        return securityProblem(
                HttpStatus.UNAUTHORIZED,
                "error.security.unauthorized.title", "Authentication failed",
                "error.security.unauthorized.detail", "Authentication credentials were not accepted",
                "security.authentication.failed",
                request,
                ex
        );
    }

    /**
     * Handles access denied errors (403 Forbidden).
     *
     * @param ex      the exception that occurred
     * @param request the current web request
     * @return a response entity containing the problem detail
     */
    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ProblemDetail> handleAccessDeniedException(AccessDeniedException ex, WebRequest request) {
        return securityProblem(
                HttpStatus.FORBIDDEN,
                "error.security.forbidden.title", "Access denied",
                "error.security.forbidden.detail", "You do not have permission to access this resource",
                "security.access.denied",
                request,
                ex
        );
    }

    private ResponseEntity<ProblemDetail> securityProblem(HttpStatus fallbackStatus,
                                                          String titleKey, String defaultTitle,
                                                          String detailKey, String defaultDetail,
                                                          String code,
                                                          WebRequest request,
                                                          Exception ex) {
        HttpStatus status = support.resolveStatus(code, fallbackStatus);
        ProblemDetail problem = ProblemFactory.create(status,
                resolveMessage(titleKey, defaultTitle),
                resolveMessage(detailKey, defaultDetail),
                code,
                request,
                properties,
                ex);
        support.enrich(problem, code);
        support.publish(code, status.value(), request, ex);
        return ResponseEntity.status(status).body(problem);
    }

    private String resolveMessage(String code, String defaultMessage) {
        if (!properties.isMessageLocalization()) {
            return defaultMessage;
        }
        Locale locale = LocaleContextHolder.getLocale();
        return messageSource.getMessage(code, new Object[]{}, defaultMessage, locale);
    }
}
