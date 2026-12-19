package it.dlpm.springresterrorhandler.exception;

import it.dlpm.springresterrorhandler.autoconfigure.ErrorHandlerProperties;
import jakarta.persistence.EntityNotFoundException;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.Mockito;
import org.springframework.context.MessageSource;
import org.springframework.core.MethodParameter;
import org.springframework.http.*;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.http.converter.HttpMessageNotWritableException;
import org.springframework.mock.http.MockHttpInputMessage;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.HttpMediaTypeNotAcceptableException;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MissingPathVariableException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.context.request.ServletWebRequest;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.servlet.NoHandlerFoundException;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.params.provider.Arguments.arguments;
import static org.mockito.Mockito.when;

class RestExceptionHandlerTest {

    private RestExceptionHandler handler;
    private MessageSource messageSource;
    private ErrorHandlerProperties props;
    private WebRequest webRequest;

    @BeforeEach
    void setUp() {
        messageSource = Mockito.mock(MessageSource.class);
        props = new ErrorHandlerProperties();
        props.setMessageLocalization(false);
        handler = new RestExceptionHandler(messageSource, props);
        webRequest = requestForPath("/api/test");
    }

    @Nested
    @DisplayName("Client request failures")
    class ClientRequestFailures {

        @Test
        void typeMismatchReturns400ProblemDetail() {
            MethodArgumentTypeMismatchException ex = new MethodArgumentTypeMismatchException(
                    "123", Integer.class, "id", null, new IllegalArgumentException("Invalid type"));

            ResponseEntity<Object> response = handler.handleTypeMismatch(ex, webRequest);
            ProblemDetail body = asProblem(response);

            assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
            assertThat(body.getTitle()).isEqualTo("Type mismatch");
            assertThat(body.getType().toString()).isEqualTo("request.parameter.type-mismatch");
            assertThat(body.getProperties()).containsEntry("code", "request.parameter.type-mismatch");
        }

        @Test
        void missingRequestParameterReturns400WithParameterName() {
            MissingServletRequestParameterException ex = new MissingServletRequestParameterException("id", "Long");

            ResponseEntity<Object> response = handler.handleMissingServletRequestParameter(
                    ex, new HttpHeaders(), HttpStatus.BAD_REQUEST, webRequest);
            ProblemDetail body = asProblem(response);

            assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
            assertThat(body.getTitle()).isEqualTo("Missing parameter");
            assertThat(body.getDetail()).contains("id");
            assertThat(body.getProperties()).containsEntry("code", "request.parameter.missing");
        }

        @Test
        void missingPathVariableReturns400WithVariableName() throws NoSuchMethodException {
            MethodParameter methodParameter = new MethodParameter(SamplePathController.class.getDeclaredMethod("get", String.class), 0);
            MissingPathVariableException ex = new MissingPathVariableException("id", methodParameter);

            ResponseEntity<Object> response = handler.handleMissingPathVariable(
                    ex, new HttpHeaders(), HttpStatus.BAD_REQUEST, webRequest);
            ProblemDetail body = asProblem(response);

            assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
            assertThat(body.getTitle()).isEqualTo("Missing path variable");
            assertThat(body.getDetail()).contains("id");
            assertThat(body.getProperties()).containsEntry("code", "request.path-variable.missing");
        }

        @Test
        void methodNotSupportedReturns405WithAllowedMethods() {
            HttpRequestMethodNotSupportedException ex = new HttpRequestMethodNotSupportedException(
                    "POST", List.of(HttpMethod.GET.name(), HttpMethod.PUT.name()));

            ResponseEntity<Object> response = handler.handleHttpRequestMethodNotSupported(
                    ex, new HttpHeaders(), HttpStatus.METHOD_NOT_ALLOWED, webRequest);
            ProblemDetail body = asProblem(response);

            assertThat(response.getStatusCode()).isEqualTo(HttpStatus.METHOD_NOT_ALLOWED);
            assertThat(body.getProperties()).containsEntry("code", "request.method.not-supported");
            @SuppressWarnings("unchecked")
            List<String> allowedMethods = (List<String>) body.getProperties().get("allowedMethods");
            assertThat(allowedMethods).contains("GET", "PUT");
        }

        @Test
        void mediaTypeNotSupportedReturns415AndSupportedList() {
            HttpMediaTypeNotSupportedException ex = new HttpMediaTypeNotSupportedException(
                    MediaType.TEXT_PLAIN, List.of(MediaType.APPLICATION_JSON, MediaType.APPLICATION_XML));

            ResponseEntity<Object> response = handler.handleHttpMediaTypeNotSupported(
                    ex, new HttpHeaders(), HttpStatus.UNSUPPORTED_MEDIA_TYPE, webRequest);
            ProblemDetail body = asProblem(response);

            assertThat(response.getStatusCode()).isEqualTo(HttpStatus.UNSUPPORTED_MEDIA_TYPE);
            assertThat(body.getProperties()).containsEntry("code", "request.media-type.not-supported");
            @SuppressWarnings("unchecked")
            List<MediaType> supported = (List<MediaType>) body.getProperties().get("supported");
            assertThat(supported).contains(MediaType.APPLICATION_JSON, MediaType.APPLICATION_XML);
        }

        @Test
        void mediaTypeNotAcceptableReturns406AndSupportedList() {
            HttpMediaTypeNotAcceptableException ex = new HttpMediaTypeNotAcceptableException(
                    List.of(MediaType.APPLICATION_JSON));

            ResponseEntity<Object> response = handler.handleHttpMediaTypeNotAcceptable(
                    ex, new HttpHeaders(), HttpStatus.NOT_ACCEPTABLE, webRequest);
            ProblemDetail body = asProblem(response);

            assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_ACCEPTABLE);
            assertThat(body.getProperties()).containsEntry("code", "request.media-type.not-acceptable");
            @SuppressWarnings("unchecked")
            List<MediaType> supported = (List<MediaType>) body.getProperties().get("supported");
            assertThat(supported).contains(MediaType.APPLICATION_JSON);
        }

        @Test
        void unreadableBodyReturns400WithStableCode() {
            HttpMessageNotReadableException ex = new HttpMessageNotReadableException(
                    "Malformed JSON", new MockHttpInputMessage(new byte[0]));

            ResponseEntity<Object> response = handler.handleHttpMessageNotReadable(
                    ex, new HttpHeaders(), HttpStatus.BAD_REQUEST, webRequest);
            ProblemDetail body = asProblem(response);

            assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
            assertThat(body.getTitle()).isEqualTo("Malformed JSON request");
            assertThat(body.getProperties()).containsEntry("code", "request.body.invalid");
        }

        @Test
        void constraintViolationReturns400WithValidationErrors() {
            ConstraintViolation<Object> violation = Mockito.mock(ConstraintViolation.class);
            when(violation.getRootBeanClass()).thenReturn(Object.class);
            when(violation.getInvalidValue()).thenReturn("bad");
            when(violation.getMessage()).thenReturn("must not be null");

            ResponseEntity<Object> response = handler.handleConstraintViolation(
                    new ConstraintViolationException(Set.of(violation)), webRequest);
            ProblemDetail body = asProblem(response);

            assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
            assertThat(body.getProperties()).containsEntry("code", "constraint.violation");
            assertThat(body.getProperties()).containsKey("errors");
            assertThat((List<?>) body.getProperties().get("errors")).hasSize(1);
        }

        @Test
        void maxUploadSizeExceededReturns413() {
            ResponseEntity<Object> response = handler.handleMaxUploadSizeExceededException(
                    new MaxUploadSizeExceededException(1024), new HttpHeaders(),
                    HttpStatus.PAYLOAD_TOO_LARGE, webRequest);
            ProblemDetail body = asProblem(response);

            assertThat(response.getStatusCode()).isEqualTo(HttpStatus.PAYLOAD_TOO_LARGE);
            assertThat(body.getProperties()).containsEntry("code", "request.upload.too-large");
        }
    }

    @Nested
    @DisplayName("Missing resource failures")
    class MissingResourceFailures {

        @Test
        void resourceNotFoundReturns404WithCanonicalCode() {
            ResponseEntity<Object> response = handler.handleResourceNotFound(
                    new ResourceNotFoundException("User not found"), webRequest);
            ProblemDetail body = asProblem(response);

            assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
            assertThat(body.getDetail()).isEqualTo("User not found");
            assertThat(body.getProperties()).containsEntry("code", "business.resource.not-found");
            assertThat(body.getType().toString()).isEqualTo("business.resource.not-found");
        }

        @Test
        void entityNotFoundReturns404WithSameShape() {
            ResponseEntity<Object> response = handler.handleEntityNotFound(
                    new EntityNotFoundException("User not found"), webRequest);
            ProblemDetail body = asProblem(response);

            assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
            assertThat(body.getTitle()).isEqualTo("Resource not found");
            assertThat(body.getDetail()).isEqualTo("User not found");
            assertThat(body.getProperties()).containsEntry("code", "business.resource.not-found");
            assertThat(body.getType().toString()).isEqualTo("business.resource.not-found");
        }

        @Test
        void entityNotFoundWithNullMessageFallsBackToDefaultDetail() {
            ResponseEntity<Object> response = handler.handleEntityNotFound(
                    new EntityNotFoundException(), webRequest);
            ProblemDetail body = asProblem(response);

            assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
            assertThat(body.getDetail()).isEqualTo("The requested resource was not found");
        }

        @Test
        void noHandlerFoundReturns404WithStableCode() {
            NoHandlerFoundException ex = new NoHandlerFoundException("GET", "/missing", new HttpHeaders());

            ResponseEntity<Object> response = handler.handleNoHandlerFoundException(
                    ex, new HttpHeaders(), HttpStatus.NOT_FOUND, requestForPath("/missing"));
            ProblemDetail body = asProblem(response);

            assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
            assertThat(body.getProperties()).containsEntry("code", "request.resource.not-found");
        }
    }

    @Nested
    @DisplayName("Business and server failures")
    class BusinessAndServerFailures {

        @ParameterizedTest(name = "{index} => status={1}, code={2}")
        @MethodSource("it.dlpm.springresterrorhandler.exception.RestExceptionHandlerTest#businessCases")
        void businessExceptionsMapStatusAndCode(BusinessException exception, HttpStatus expectedStatus, String expectedCode) {
            ResponseEntity<Object> response = handler.handleBusinessException(exception, webRequest);
            ProblemDetail body = asProblem(response);

            assertThat(response.getStatusCode()).isEqualTo(expectedStatus);
            assertThat(body.getProperties()).containsEntry("code", expectedCode);
            assertThat(body.getTitle()).isEqualTo("Business rule violated");
        }

        @Test
        void genericBusinessExceptionWithoutStatusFallsBackTo409() {
            BusinessException ex = new BusinessException("Operation invalid") {
                @Override
                public HttpStatus getStatus() {
                    return null;
                }
            };

            ResponseEntity<Object> response = handler.handleBusinessException(ex, webRequest);
            ProblemDetail body = asProblem(response);

            assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
            assertThat(body.getProperties()).containsEntry("code", "business.generic");
        }

        @Test
        void illegalArgumentReturns400WithSystemCode() {
            ResponseEntity<Object> response = handler.handleIllegalArgument(
                    new IllegalArgumentException("invalid argument"), webRequest);
            ProblemDetail body = asProblem(response);

            assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
            assertThat(body.getProperties()).containsEntry("code", "system.illegal-argument");
        }

        @Test
        void illegalStateReturns500WithSystemCode() {
            ResponseEntity<Object> response = handler.handleIllegalState(
                    new IllegalStateException("illegal state"), webRequest);
            ProblemDetail body = asProblem(response);

            assertThat(response.getStatusCode()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
            assertThat(body.getProperties()).containsEntry("code", "system.illegal-state");
        }

        @Test
        void nullPointerReturns500WithStableCode() {
            ResponseEntity<Object> response = handler.handleNullPointer(
                    new NullPointerException("npe"), webRequest);
            ProblemDetail body = asProblem(response);

            assertThat(response.getStatusCode()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
            assertThat(body.getProperties()).containsEntry("code", "system.null-pointer");
        }

        @Test
        void messageNotWritableReturns500WithStableCode() {
            ResponseEntity<Object> response = handler.handleHttpMessageNotWritable(
                    new HttpMessageNotWritableException("serialization failed"),
                    new HttpHeaders(),
                    HttpStatus.INTERNAL_SERVER_ERROR,
                    webRequest);
            ProblemDetail body = asProblem(response);

            assertThat(response.getStatusCode()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
            assertThat(body.getProperties()).containsEntry("code", "response.write.failure");
        }

        @Test
        void catchAllMasksInternalDetailByDefault() {
            props.setExposeInternalDetail(false);
            handler = new RestExceptionHandler(messageSource, props);

            ResponseEntity<Object> response = handler.handleAll(
                    new RuntimeException("Sensitive internal message"), webRequest);
            ProblemDetail body = asProblem(response);

            assertThat(response.getStatusCode()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
            assertThat(body.getDetail()).isEqualTo("An unexpected error occurred");
            assertThat(body.getDetail()).doesNotContain("Sensitive");
        }

        @Test
        void catchAllCanExposeDetailWhenExplicitlyEnabled() {
            props.setExposeInternalDetail(true);
            handler = new RestExceptionHandler(messageSource, props);

            ResponseEntity<Object> response = handler.handleAll(
                    new RuntimeException("Sensitive internal message"), webRequest);
            ProblemDetail body = asProblem(response);

            assertThat(response.getStatusCode()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
            assertThat(body.getDetail()).isEqualTo("Sensitive internal message");
        }

        @Test
        void typeBaseUriIsAppliedToProblemType() {
            props.setTypeBaseUri("https://api.example.com/errors");
            handler = new RestExceptionHandler(messageSource, props);

            ResponseEntity<Object> response = handler.handleResourceNotFound(
                    new ResourceNotFoundException("Not found"), webRequest);
            ProblemDetail body = asProblem(response);

            assertThat(body.getType().toString())
                    .startsWith("https://api.example.com/errors/")
                    .endsWith("business.resource.not-found");
        }
    }

    static Stream<org.junit.jupiter.params.provider.Arguments> businessCases() {
        return Stream.of(
                arguments(new ConflictException("already exists"), HttpStatus.CONFLICT, "business.conflict"),
                arguments(new UnprocessableEntityException("unprocessable"), HttpStatus.UNPROCESSABLE_ENTITY, "business.unprocessable-entity"),
                arguments(new TooManyRequestsException("too many"), HttpStatus.TOO_MANY_REQUESTS, "business.too-many-requests")
        );
    }

    private ProblemDetail asProblem(ResponseEntity<Object> response) {
        assertThat(response.getBody()).isInstanceOf(ProblemDetail.class);
        return (ProblemDetail) response.getBody();
    }

    private ServletWebRequest requestForPath(String path) {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setRequestURI(path);
        return new ServletWebRequest(request);
    }

    private static class SamplePathController {
        @SuppressWarnings("unused")
        void get(String id) {
        }
    }
}