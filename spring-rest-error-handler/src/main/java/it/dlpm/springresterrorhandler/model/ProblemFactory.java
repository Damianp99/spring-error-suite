package it.dlpm.springresterrorhandler.model;

import it.dlpm.springresterrorhandler.autoconfigure.ErrorHandlerProperties;
import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.MDC;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.lang.Nullable;
import org.springframework.web.context.request.ServletWebRequest;
import org.springframework.web.context.request.WebRequest;

import java.net.URI;
import java.time.OffsetDateTime;
import java.util.Optional;

/**
 * Factory class for creating {@link ProblemDetail} instances.
 * <p>
 * This utility class builds RFC 9457 compliant problem details, enriching them with standard
 * fields like timestamp, code, path, and optional trace ID and stack trace.
 * </p>
 */
public final class ProblemFactory {

    private static final String TRACE_PARAM = "trace";
    private static final String TRACE_ID_HEADER = "X-B3-TraceId";
    private static final String TRACE_ID_MDC_KEY = "traceId";

    /**
     * Private constructor to prevent instantiation.
     */
    private ProblemFactory() {
    }

    /**
     * Creates a new {@link ProblemDetail} instance.
     *
     * @param status     the HTTP status
     * @param title      the problem title
     * @param detail     the detailed error message
     * @param code       the unique error code
     * @param request    the current web request
     * @param properties the error handler properties
     * @param ex         the exception that caused the error (optional, for stack trace)
     * @return the created problem detail
     */
    public static ProblemDetail create(HttpStatus status,
                                       String title,
                                       String detail,
                                       String code,
                                       WebRequest request,
                                       ErrorHandlerProperties properties,
                                       @Nullable Throwable ex) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, detail);
        problem.setTitle(title);
        problem.setType(resolveTypeUri(code, properties));
        problem.setProperty("code", code);
        problem.setProperty("timestamp", OffsetDateTime.now());

        extractPath(request).ifPresent(path -> {
            problem.setInstance(URI.create(path));
            problem.setProperty("path", path);
        });
        resolveTraceId(request).ifPresent(traceId -> problem.setProperty("traceId", traceId));

        if (shouldIncludeStacktrace(properties, request)) {
            problem.setProperty("stacktrace", ex != null ? getStackTrace(ex) : null);
        }

        return problem;
    }

    /**
     * Creates a new {@link ProblemDetail} instance without an exception (no stack trace).
     *
     * @param status     the HTTP status
     * @param title      the problem title
     * @param detail     the detailed error message
     * @param code       the unique error code
     * @param request    the current web request
     * @param properties the error handler properties
     * @return the created problem detail
     */
    public static ProblemDetail create(HttpStatus status,
                                       String title,
                                       String detail,
                                       String code,
                                       WebRequest request,
                                       ErrorHandlerProperties properties) {
        return create(status, title, detail, code, request, properties, null);
    }

    /**
     * Resolves the RFC 9457 type URI. If typeBaseUri is set, returns base + "/" + code; otherwise the code as URI.
     */
    private static URI resolveTypeUri(String code, ErrorHandlerProperties properties) {
        String base = properties.getTypeBaseUri();
        if (base != null && !base.isBlank()) {
            String normalized = base.endsWith("/") ? base : base + "/";
            return URI.create(normalized + code);
        }
        return URI.create(code);
    }

    /**
     * Determines whether to include the stack trace in the response.
     *
     * @param properties the configuration properties
     * @param request    the web request
     * @return true if stack trace should be included
     */
    private static boolean shouldIncludeStacktrace(ErrorHandlerProperties properties, WebRequest request) {
        boolean traceParamRequested = false;
        String param = request.getParameter(TRACE_PARAM);
        if (param != null) {
            traceParamRequested = Boolean.parseBoolean(param);
        }
        return properties.shouldIncludeStacktrace(traceParamRequested);
    }

    /**
     * Extracts the request path.
     *
     * @param request the web request
     * @return an Optional containing the path if found
     */
    private static Optional<String> extractPath(WebRequest request) {
        if (request instanceof ServletWebRequest servletWebRequest) {
            HttpServletRequest httpServletRequest = servletWebRequest.getRequest();
            String path = httpServletRequest.getRequestURI();
            return Optional.ofNullable(path);
        }
        return Optional.empty();
    }

    /**
     * Resolves the trace ID from MDC or request headers.
     *
     * @param request the web request
     * @return an Optional containing the trace ID if found
     */
    private static Optional<String> resolveTraceId(WebRequest request) {
        String mdcTraceId = MDC.get(TRACE_ID_MDC_KEY);
        if (mdcTraceId != null) {
            return Optional.of(mdcTraceId);
        }
        if (request instanceof ServletWebRequest servletWebRequest) {
            HttpServletRequest httpServletRequest = servletWebRequest.getRequest();
            String headerTraceId = httpServletRequest.getHeader(TRACE_ID_HEADER);
            if (headerTraceId != null && !headerTraceId.isBlank()) {
                return Optional.of(headerTraceId);
            }
        }
        return Optional.empty();
    }

    /**
     * Converts a throwable stack trace to a string.
     *
     * @param throwable the exception
     * @return the stack trace as a string
     */
    private static String getStackTrace(Throwable throwable) {
        StringBuilder builder = new StringBuilder();
        for (StackTraceElement element : throwable.getStackTrace()) {
            builder.append(element.toString()).append('\n');
        }
        return builder.toString();
    }
}
