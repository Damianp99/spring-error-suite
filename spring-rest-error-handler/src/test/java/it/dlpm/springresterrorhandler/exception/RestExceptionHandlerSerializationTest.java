package it.dlpm.springresterrorhandler.exception;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import it.dlpm.springresterrorhandler.autoconfigure.ErrorHandlerProperties;
import jakarta.persistence.EntityNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.context.support.StaticMessageSource;
import org.springframework.core.MethodParameter;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.json.Jackson2ObjectMapperBuilder;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.context.request.ServletWebRequest;
import org.springframework.web.context.request.WebRequest;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Tests the serialization of {@link org.springframework.http.ProblemDetail} in {@link RestExceptionHandler}.
 */
class RestExceptionHandlerSerializationTest {

    private final StaticMessageSource messageSource = new StaticMessageSource();
    private ErrorHandlerProperties properties;
    private RestExceptionHandler handler;
    private ObjectMapper objectMapper;

    @BeforeEach
    void setUp() {
        properties = new ErrorHandlerProperties();
        handler = new RestExceptionHandler(messageSource, properties);
        objectMapper = Jackson2ObjectMapperBuilder.json().build();
    }

    @Test
    void serializesValidationErrors() throws Exception {
        BeanPropertyBindingResult bindingResult = new BeanPropertyBindingResult(new Sample(), "sample");
        bindingResult.addError(new FieldError("sample", "name", "must not be blank"));
        MethodParameter parameter = new MethodParameter(SampleController.class.getDeclaredMethod("create", Sample.class), 0);
        MethodArgumentNotValidException ex = new MethodArgumentNotValidException(parameter, bindingResult);

        MockHttpServletRequest servletRequest = new MockHttpServletRequest();
        servletRequest.setRequestURI("/api/samples");
        WebRequest request = new ServletWebRequest(servletRequest);
        ResponseEntity<Object> response = handler.handleMethodArgumentNotValid(ex, new HttpHeaders(), HttpStatus.BAD_REQUEST, request);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        Map<String, Object> payload = objectMapper.convertValue(response.getBody(), new TypeReference<>() {
        });
        assertThat(payload).containsEntry("type", "validation.failed");
        assertThat(payload).containsEntry("code", "validation.failed");
        assertThat(payload).containsEntry("title", "Validation failed");
        assertThat(payload).containsKey("timestamp");
        assertThat(payload).containsEntry("path", "/api/samples");
        assertThat(payload).containsEntry("status", 400);
        assertThat(payload).containsKey("errors");
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> errors = (List<Map<String, Object>>) payload.get("errors");
        assertThat(errors).hasSize(1);
        assertThat(errors.getFirst())
                .containsEntry("field", "name")
                .containsEntry("object", "sample")
                .containsEntry("message", "must not be blank");
    }

    @Test
    void serializesResourceNotFoundProblem() {
        MockHttpServletRequest servletRequest = new MockHttpServletRequest();
        servletRequest.setRequestURI("/api/orders/42");
        WebRequest request = new ServletWebRequest(servletRequest);
        ResponseEntity<Object> response = handler.handleResourceNotFound(new ResourceNotFoundException("order-42 not found"), request);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        Map<String, Object> payload = objectMapper.convertValue(response.getBody(), new TypeReference<>() {
        });
        assertThat(payload).containsEntry("code", "business.resource.not-found");
        assertThat(payload).containsEntry("type", "business.resource.not-found");
        assertThat(payload).containsEntry("status", 404);
        assertThat(payload).containsEntry("title", "Resource not found");
        assertThat(payload).containsEntry("detail", "order-42 not found");
        assertThat(payload).containsEntry("path", "/api/orders/42");
        assertThat(payload).containsKey("timestamp");
    }

    @Test
    void serializesEntityNotFoundWithSameShapeAsResourceNotFound() {
        MockHttpServletRequest servletRequest = new MockHttpServletRequest();
        servletRequest.setRequestURI("/api/orders/42");
        WebRequest request = new ServletWebRequest(servletRequest);
        String detail = "Order 42 not found";

        Map<String, Object> resourcePayload = objectMapper.convertValue(
                handler.handleResourceNotFound(new ResourceNotFoundException(detail), request).getBody(),
                new TypeReference<>() {
                });
        Map<String, Object> entityPayload = objectMapper.convertValue(
                handler.handleEntityNotFound(new EntityNotFoundException(detail), request).getBody(),
                new TypeReference<>() {
                });

        assertThat(entityPayload).containsEntry("status", 404);
        assertThat(entityPayload).containsEntry("title", "Resource not found");
        assertThat(entityPayload).containsEntry("detail", detail);
        assertThat(entityPayload).containsEntry("code", "business.resource.not-found");
        assertThat(entityPayload).containsEntry("type", "business.resource.not-found");
        assertThat(entityPayload).containsEntry("path", "/api/orders/42");
        assertThat(entityPayload).containsKey("timestamp");

        assertThat(entityPayload.get("status")).isEqualTo(resourcePayload.get("status"));
        assertThat(entityPayload.get("title")).isEqualTo(resourcePayload.get("title"));
        assertThat(entityPayload.get("code")).isEqualTo(resourcePayload.get("code"));
        assertThat(entityPayload.get("type")).isEqualTo(resourcePayload.get("type"));
        assertThat(entityPayload).containsKeys("detail", "path", "timestamp");
    }

    @Test
    void serializesEntityNotFoundWithNullMessageUsingDefaultDetail() {
        MockHttpServletRequest servletRequest = new MockHttpServletRequest();
        servletRequest.setRequestURI("/api/orders/42");
        WebRequest request = new ServletWebRequest(servletRequest);

        Map<String, Object> payload = objectMapper.convertValue(
                handler.handleEntityNotFound(new EntityNotFoundException(), request).getBody(),
                new TypeReference<>() {
                });

        assertThat(payload).containsEntry("status", 404);
        assertThat(payload).containsEntry("code", "business.resource.not-found");
        assertThat(payload).containsEntry("detail", "The requested resource was not found");
    }

    @Test
    void serializesBusinessSpecificCodes() {
        WebRequest request = new ServletWebRequest(new MockHttpServletRequest());

        Map<String, Object> conflictPayload = objectMapper.convertValue(
                handler.handleBusinessException(new ConflictException("duplicate"), request).getBody(),
                new TypeReference<>() {
                });
        Map<String, Object> unprocessablePayload = objectMapper.convertValue(
                handler.handleBusinessException(new UnprocessableEntityException("invalid-state"), request).getBody(),
                new TypeReference<>() {
                });
        Map<String, Object> tooManyPayload = objectMapper.convertValue(
                handler.handleBusinessException(new TooManyRequestsException("rate-limit"), request).getBody(),
                new TypeReference<>() {
                });

        assertThat(conflictPayload).containsEntry("code", "business.conflict");
        assertThat(unprocessablePayload).containsEntry("code", "business.unprocessable-entity");
        assertThat(tooManyPayload).containsEntry("code", "business.too-many-requests");
    }

    private interface SampleController {
        void create(Sample sample);
    }

    private static class Sample {
        private String name;

        public String getName() {
            return name;
        }

        public void setName(String name) {
            this.name = name;
        }
    }
}
