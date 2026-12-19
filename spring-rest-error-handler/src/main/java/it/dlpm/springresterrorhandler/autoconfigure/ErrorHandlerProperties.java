package it.dlpm.springresterrorhandler.autoconfigure;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Configuration properties for the error handler library.
 * <p>
 * These properties are prefixed with {@code error-handler}.
 * </p>
 */
@ConfigurationProperties(prefix = "error-handler")
public class ErrorHandlerProperties {

    /**
     * Creates the configuration properties instance with production-safe defaults.
     */
    public ErrorHandlerProperties() {
    }

    /**
     * Policy for including stack traces in the error response.
     */
    public enum StacktracePolicy {
        /**
         * Never include stack traces.
         */
        NEVER,
        /**
         * Always include stack traces.
         */
        ALWAYS,
        /**
         * Include stack traces only if the request parameter {@code trace} is present.
         */
        ON_PARAM
    }

    /**
     * Logging level for handled exceptions. When not OFF, the exception is logged at the given level.
     */
    public enum LoggingLevel {
        /**
         * Do not log handled exceptions.
         */
        OFF,
        /**
         * Log as ERROR.
         */
        ERROR,
        /**
         * Log as WARN.
         */
        WARN,
        /**
         * Log as DEBUG (full stack trace typically included by logging config).
         */
        DEBUG
    }

    /**
     * The policy for including stack traces. Default is {@link StacktracePolicy#NEVER}.
     */
    private StacktracePolicy includeStacktrace = StacktracePolicy.NEVER;

    /**
     * Whether to enable message localization. Default is {@code true}.
     */
    private boolean messageLocalization = true;

    /**
     * Base URI for the problem {@code type} field (RFC 9457). If set, type will be baseUri + code
     * (e.g. "https://api.example.com/errors/" + "validation.failed"). Should not include trailing slash.
     */
    private String typeBaseUri;

    /**
     * Level at which to log handled exceptions. Default is {@link LoggingLevel#OFF}.
     */
    private LoggingLevel loggingLevel = LoggingLevel.OFF;

    /**
     * Whether to expose internal exception messages in the catch-all handler (500). When {@code false},
     * a generic message is returned to avoid leaking implementation details. Default is {@code false}.
     */
    private boolean exposeInternalDetail = false;

    /**
     * Gets the policy for including stack traces.
     *
     * @return the configured stacktrace policy
     */
    public StacktracePolicy getIncludeStacktrace() {
        return includeStacktrace;
    }

    /**
     * Checks if message localization is enabled.
     *
     * @return {@code true} if localization is enabled, {@code false} otherwise
     */
    public boolean isMessageLocalization() {
        return messageLocalization;
    }

    /**
     * Gets the base URI used to build RFC 9457 {@code type} values.
     *
     * @return the configured base URI, or {@code null} if not set
     */
    public String getTypeBaseUri() {
        return typeBaseUri;
    }

    /**
     * Gets the logging level used for handled exceptions.
     *
     * @return the configured logging level
     */
    public LoggingLevel getLoggingLevel() {
        return loggingLevel;
    }

    /**
     * Checks whether internal exception details are exposed for generic 500 errors.
     *
     * @return {@code true} if internal messages are exposed, {@code false} otherwise
     */
    public boolean isExposeInternalDetail() {
        return exposeInternalDetail;
    }

    /**
     * Sets the policy for including stack traces.
     *
     * @param includeStacktrace the stacktrace policy to set
     */
    public void setIncludeStacktrace(StacktracePolicy includeStacktrace) {
        this.includeStacktrace = includeStacktrace;
    }

    /**
     * Sets whether message localization should be enabled.
     *
     * @param messageLocalization {@code true} to enable localization, {@code false} to disable
     */
    public void setMessageLocalization(boolean messageLocalization) {
        this.messageLocalization = messageLocalization;
    }

    /**
     * Determines whether the stack trace should be included in the response based on the configured policy
     * and the presence of the trace parameter.
     *
     * @param traceParamRequested whether the trace parameter was requested in the URL
     * @return {@code true} if the stack trace should be included, {@code false} otherwise
     */
    public boolean shouldIncludeStacktrace(boolean traceParamRequested) {
        return includeStacktrace == StacktracePolicy.ALWAYS
                || (includeStacktrace == StacktracePolicy.ON_PARAM && traceParamRequested);
    }

    /**
     * Sets the base URI used to build RFC 9457 {@code type} values.
     *
     * @param typeBaseUri the base URI to use
     */
    public void setTypeBaseUri(String typeBaseUri) {
        this.typeBaseUri = typeBaseUri;
    }

    /**
     * Sets the logging level used for handled exceptions.
     *
     * @param loggingLevel the logging level to use
     */
    public void setLoggingLevel(LoggingLevel loggingLevel) {
        this.loggingLevel = loggingLevel;
    }

    /**
     * Sets whether internal exception details are exposed for generic 500 errors.
     *
     * @param exposeInternalDetail {@code true} to expose internal messages, {@code false} otherwise
     */
    public void setExposeInternalDetail(boolean exposeInternalDetail) {
        this.exposeInternalDetail = exposeInternalDetail;
    }
}
