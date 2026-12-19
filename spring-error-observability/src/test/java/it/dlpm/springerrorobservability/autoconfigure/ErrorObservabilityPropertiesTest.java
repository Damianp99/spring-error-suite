package it.dlpm.springerrorobservability.autoconfigure;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class ErrorObservabilityPropertiesTest {

    @Test
    void defaultsEnableAllTags() {
        ErrorObservabilityProperties properties = new ErrorObservabilityProperties();

        assertThat(properties.isEnabled()).isTrue();
        assertThat(properties.getMetricName()).isEqualTo("app.errors.total");
        assertThat(properties.isIncludeErrorCode()).isTrue();
        assertThat(properties.isIncludeStatus()).isTrue();
        assertThat(properties.isIncludeRoute()).isTrue();
        assertThat(properties.isIncludeMethod()).isTrue();
        assertThat(properties.isIncludeSeverity()).isTrue();
        assertThat(properties.isIncludeRetryable()).isTrue();
    }

    @Test
    void settersOverrideEveryFlag() {
        ErrorObservabilityProperties properties = new ErrorObservabilityProperties();
        properties.setEnabled(false);
        properties.setMetricName("custom.errors");
        properties.setIncludeErrorCode(false);
        properties.setIncludeStatus(false);
        properties.setIncludeRoute(false);
        properties.setIncludeMethod(false);
        properties.setIncludeSeverity(false);
        properties.setIncludeRetryable(false);

        assertThat(properties.isEnabled()).isFalse();
        assertThat(properties.getMetricName()).isEqualTo("custom.errors");
        assertThat(properties.isIncludeErrorCode()).isFalse();
        assertThat(properties.isIncludeStatus()).isFalse();
        assertThat(properties.isIncludeRoute()).isFalse();
        assertThat(properties.isIncludeMethod()).isFalse();
        assertThat(properties.isIncludeSeverity()).isFalse();
        assertThat(properties.isIncludeRetryable()).isFalse();
    }
}
