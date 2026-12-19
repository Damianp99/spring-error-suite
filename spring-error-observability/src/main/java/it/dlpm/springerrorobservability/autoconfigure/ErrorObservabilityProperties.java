package it.dlpm.springerrorobservability.autoconfigure;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Configuration properties for error observability.
 */
@ConfigurationProperties(prefix = "error-observability")
public class ErrorObservabilityProperties {

    private boolean enabled = true;
    private String metricName = "app.errors.total";
    private boolean includeErrorCode = true;
    private boolean includeStatus = true;
    private boolean includeRoute = true;
    private boolean includeMethod = true;
    private boolean includeSeverity = true;
    private boolean includeRetryable = true;

    /**
     * Creates the properties with production-safe defaults.
     */
    public ErrorObservabilityProperties() {
    }

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public String getMetricName() {
        return metricName;
    }

    public void setMetricName(String metricName) {
        this.metricName = metricName;
    }

    public boolean isIncludeErrorCode() {
        return includeErrorCode;
    }

    public void setIncludeErrorCode(boolean includeErrorCode) {
        this.includeErrorCode = includeErrorCode;
    }

    public boolean isIncludeStatus() {
        return includeStatus;
    }

    public void setIncludeStatus(boolean includeStatus) {
        this.includeStatus = includeStatus;
    }

    public boolean isIncludeRoute() {
        return includeRoute;
    }

    public void setIncludeRoute(boolean includeRoute) {
        this.includeRoute = includeRoute;
    }

    public boolean isIncludeMethod() {
        return includeMethod;
    }

    public void setIncludeMethod(boolean includeMethod) {
        this.includeMethod = includeMethod;
    }

    public boolean isIncludeSeverity() {
        return includeSeverity;
    }

    public void setIncludeSeverity(boolean includeSeverity) {
        this.includeSeverity = includeSeverity;
    }

    public boolean isIncludeRetryable() {
        return includeRetryable;
    }

    public void setIncludeRetryable(boolean includeRetryable) {
        this.includeRetryable = includeRetryable;
    }
}
