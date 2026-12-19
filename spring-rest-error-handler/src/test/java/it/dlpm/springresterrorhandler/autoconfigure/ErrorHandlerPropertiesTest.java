package it.dlpm.springresterrorhandler.autoconfigure;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.params.provider.Arguments.arguments;

/**
 * Tests for {@link ErrorHandlerProperties}.
 */
class ErrorHandlerPropertiesTest {

    @Test
    void defaultsAreSafeForProduction() {
        ErrorHandlerProperties properties = new ErrorHandlerProperties();
        assertThat(properties.getIncludeStacktrace()).isEqualTo(ErrorHandlerProperties.StacktracePolicy.NEVER);
        assertThat(properties.isMessageLocalization()).isTrue();
        assertThat(properties.getLoggingLevel()).isEqualTo(ErrorHandlerProperties.LoggingLevel.OFF);
        assertThat(properties.isExposeInternalDetail()).isFalse();
    }

    @Test
    void typeBaseUriAndLoggingLevelAreConfigurable() {
        ErrorHandlerProperties properties = new ErrorHandlerProperties();
        properties.setTypeBaseUri("https://api.example.com/errors");
        properties.setLoggingLevel(ErrorHandlerProperties.LoggingLevel.ERROR);
        properties.setExposeInternalDetail(false);

        assertThat(properties.getTypeBaseUri()).isEqualTo("https://api.example.com/errors");
        assertThat(properties.getLoggingLevel()).isEqualTo(ErrorHandlerProperties.LoggingLevel.ERROR);
        assertThat(properties.isExposeInternalDetail()).isFalse();
    }

    @ParameterizedTest(name = "{index} => policy={0}, traceRequested={1}, includeStacktrace={2}")
    @MethodSource("stacktracePolicyCases")
    void shouldIncludeStacktraceFollowsConfiguredPolicy(ErrorHandlerProperties.StacktracePolicy policy,
                                                        boolean traceRequested,
                                                        boolean expected) {
        ErrorHandlerProperties properties = new ErrorHandlerProperties();
        properties.setIncludeStacktrace(policy);

        assertThat(properties.shouldIncludeStacktrace(traceRequested)).isEqualTo(expected);
    }

    private static Stream<org.junit.jupiter.params.provider.Arguments> stacktracePolicyCases() {
        return Stream.of(
                arguments(ErrorHandlerProperties.StacktracePolicy.ALWAYS, false, true),
                arguments(ErrorHandlerProperties.StacktracePolicy.ON_PARAM, true, true),
                arguments(ErrorHandlerProperties.StacktracePolicy.ON_PARAM, false, false),
                arguments(ErrorHandlerProperties.StacktracePolicy.NEVER, true, false)
        );
    }
}
