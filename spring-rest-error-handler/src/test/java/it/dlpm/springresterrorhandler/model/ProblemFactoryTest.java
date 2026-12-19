package it.dlpm.springresterrorhandler.model;

import it.dlpm.springresterrorhandler.autoconfigure.ErrorHandlerProperties;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.slf4j.MDC;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.context.request.ServletWebRequest;
import org.springframework.web.context.request.WebRequest;

import java.net.URI;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.params.provider.Arguments.arguments;

class ProblemFactoryTest {

    private ErrorHandlerProperties properties;

    @BeforeEach
    void setUp() {
        properties = new ErrorHandlerProperties();
    }

    @AfterEach
    void clearMdc() {
        MDC.clear();
    }

    @Test
    void createBuildsCanonicalProblemDetailFields() {
        WebRequest request = requestFor("/api/orders/42", false);

        ProblemDetail problem = ProblemFactory.create(
                HttpStatus.NOT_FOUND,
                "Resource not found",
                "Order not found",
                "business.resource.not-found",
                request,
                properties,
                new IllegalArgumentException("missing")
        );

        assertThat(problem.getStatus()).isEqualTo(404);
        assertThat(problem.getTitle()).isEqualTo("Resource not found");
        assertThat(problem.getDetail()).isEqualTo("Order not found");
        assertThat(problem.getType().toString()).isEqualTo("business.resource.not-found");
        assertThat(problem.getInstance()).isEqualTo(URI.create("/api/orders/42"));
        assertThat(problem.getProperties())
                .containsEntry("code", "business.resource.not-found")
                .containsEntry("path", "/api/orders/42")
                .containsKey("timestamp");
    }

    @Test
    void createAppliesTypeBaseUriWithNormalizedSlash() {
        properties.setTypeBaseUri("https://api.example.com/errors");
        WebRequest request = requestFor("/api/orders/42", false);

        ProblemDetail problem = ProblemFactory.create(
                HttpStatus.NOT_FOUND,
                "Resource not found",
                "Order not found",
                "business.resource.not-found",
                request,
                properties
        );

        assertThat(problem.getType().toString()).isEqualTo("https://api.example.com/errors/business.resource.not-found");
    }

    @Test
    void createUsesMdcTraceIdBeforeHeaderTraceId() {
        MDC.put("traceId", "mdc-123");
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setRequestURI("/api/orders/42");
        request.addHeader("X-B3-TraceId", "header-456");

        ProblemDetail problem = ProblemFactory.create(
                HttpStatus.NOT_FOUND,
                "Resource not found",
                "Order not found",
                "business.resource.not-found",
                new ServletWebRequest(request),
                properties
        );

        assertThat(problem.getProperties()).containsEntry("traceId", "mdc-123");
    }

    @Test
    void createUsesHeaderTraceIdWhenMdcIsMissing() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setRequestURI("/api/orders/42");
        request.addHeader("X-B3-TraceId", "header-456");

        ProblemDetail problem = ProblemFactory.create(
                HttpStatus.NOT_FOUND,
                "Resource not found",
                "Order not found",
                "business.resource.not-found",
                new ServletWebRequest(request),
                properties
        );

        assertThat(problem.getProperties()).containsEntry("traceId", "header-456");
    }

    @ParameterizedTest(name = "{index} => policy={0}, traceParam={1}, stacktracePresent={2}")
    @MethodSource("stacktracePolicyCases")
    void createRespectsStacktracePolicy(ErrorHandlerProperties.StacktracePolicy policy,
                                        boolean traceParamRequested,
                                        boolean stacktraceExpected) {
        properties.setIncludeStacktrace(policy);
        WebRequest request = requestFor("/api/orders/42", traceParamRequested);

        ProblemDetail problem = ProblemFactory.create(
                HttpStatus.INTERNAL_SERVER_ERROR,
                "Internal error",
                "unexpected",
                "system.internal-error",
                request,
                properties,
                new IllegalStateException("boom")
        );

        if (stacktraceExpected) {
            assertThat(problem.getProperties()).containsKey("stacktrace");
            assertThat(problem.getProperties().get("stacktrace")).isInstanceOf(String.class);
        } else {
            assertThat(problem.getProperties()).doesNotContainKey("stacktrace");
        }
    }

    private static Stream<org.junit.jupiter.params.provider.Arguments> stacktracePolicyCases() {
        return Stream.of(
                arguments(ErrorHandlerProperties.StacktracePolicy.ALWAYS, false, true),
                arguments(ErrorHandlerProperties.StacktracePolicy.ON_PARAM, true, true),
                arguments(ErrorHandlerProperties.StacktracePolicy.ON_PARAM, false, false),
                arguments(ErrorHandlerProperties.StacktracePolicy.NEVER, true, false)
        );
    }

    private WebRequest requestFor(String path, boolean traceParamRequested) {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setRequestURI(path);
        if (traceParamRequested) {
            request.addParameter("trace", "true");
        }
        return new ServletWebRequest(request);
    }
}
