package it.dlpm.springresterrorhandler.exception;

import it.dlpm.springresterrorhandler.autoconfigure.ErrorHandlerProperties;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.context.MessageSource;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.context.request.WebRequest;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

class SecurityExceptionHandlerTest {

    private SecurityExceptionHandler handler;
    private ErrorHandlerProperties properties;
    private MessageSource messageSource;

    @BeforeEach
    void setUp() {
        properties = Mockito.mock(ErrorHandlerProperties.class);
        messageSource = Mockito.mock(MessageSource.class);
        handler = new SecurityExceptionHandler(properties, messageSource);
    }

    @Test
    void handleAuthenticationException_shouldReturnUnauthorizedResponse_withLocalizedMessages() {
        when(properties.isMessageLocalization()).thenReturn(true);
        when(messageSource.getMessage(eq("error.security.unauthorized.title"), any(Object[].class), eq("Authentication failed"), any()))
                .thenReturn("Localized Unauthorized Title");
        when(messageSource.getMessage(eq("error.security.unauthorized.detail"), any(Object[].class), eq("Authentication credentials were not accepted"), any()))
                .thenReturn("Localized Unauthorized Detail");

        WebRequest requestMock = Mockito.mock(WebRequest.class);
        AuthenticationException ex = Mockito.mock(AuthenticationException.class);

        ResponseEntity<ProblemDetail> response = handler.handleAuthenticationException(ex, requestMock);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
        ProblemDetail problem = response.getBody();
        assertThat(problem).isNotNull();
        assertThat(problem.getTitle()).isEqualTo("Localized Unauthorized Title");
        assertThat(problem.getDetail()).isEqualTo("Localized Unauthorized Detail");
        assertThat(problem.getStatus()).isEqualTo(HttpStatus.UNAUTHORIZED.value());
    }

    @Test
    void handleAuthenticationException_shouldReturnUnauthorizedResponse_withDefaultMessages() {
        when(properties.isMessageLocalization()).thenReturn(false);

        WebRequest requestMock = Mockito.mock(WebRequest.class);
        AuthenticationException ex = Mockito.mock(AuthenticationException.class);

        ResponseEntity<ProblemDetail> response = handler.handleAuthenticationException(ex, requestMock);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
        ProblemDetail problem = response.getBody();
        assertThat(problem).isNotNull();
        assertThat(problem.getTitle()).isEqualTo("Authentication failed");
        assertThat(problem.getDetail()).isEqualTo("Authentication credentials were not accepted");
        assertThat(problem.getStatus()).isEqualTo(HttpStatus.UNAUTHORIZED.value());
    }

    @Test
    void handleAccessDeniedException_shouldReturnForbiddenResponse_withDefaultMessages() {
        when(properties.isMessageLocalization()).thenReturn(false);

        WebRequest requestMock = Mockito.mock(WebRequest.class);
        AccessDeniedException ex = new AccessDeniedException("Forbidden");

        ResponseEntity<ProblemDetail> response = handler.handleAccessDeniedException(ex, requestMock);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        ProblemDetail problem = response.getBody();
        assertThat(problem).isNotNull();
        assertThat(problem.getTitle()).isEqualTo("Access denied");
        assertThat(problem.getDetail()).isEqualTo("You do not have permission to access this resource");
        assertThat(problem.getStatus()).isEqualTo(HttpStatus.FORBIDDEN.value());
        assertThat(problem.getProperties()).containsEntry("code", "security.access.denied");
    }

    @Test
    void handleAccessDeniedException_shouldReturnForbiddenResponse_withLocalizedMessages() {
        when(properties.isMessageLocalization()).thenReturn(true);
        when(messageSource.getMessage(eq("error.security.forbidden.title"), any(Object[].class), eq("Access denied"), any()))
                .thenReturn("Localized Forbidden Title");
        when(messageSource.getMessage(eq("error.security.forbidden.detail"), any(Object[].class), eq("You do not have permission to access this resource"), any()))
                .thenReturn("Localized Forbidden Detail");

        WebRequest requestMock = Mockito.mock(WebRequest.class);
        AccessDeniedException ex = new AccessDeniedException("Forbidden");

        ResponseEntity<ProblemDetail> response = handler.handleAccessDeniedException(ex, requestMock);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        ProblemDetail problem = response.getBody();
        assertThat(problem).isNotNull();
        assertThat(problem.getTitle()).isEqualTo("Localized Forbidden Title");
        assertThat(problem.getDetail()).isEqualTo("Localized Forbidden Detail");
        assertThat(problem.getProperties()).containsEntry("code", "security.access.denied");
    }
}