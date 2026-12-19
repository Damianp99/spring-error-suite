package it.dlpm.springerrorcatalog.autoconfigure;

import it.dlpm.springerrorcatalog.model.ErrorSeverity;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.ArrayList;
import java.util.List;

/**
 * Configuration properties for the error catalog.
 */
@ConfigurationProperties(prefix = "error-catalog")
public class ErrorCatalogProperties {

    private boolean enabled = true;
    private boolean useDefaults = true;
    private List<Entry> entries = new ArrayList<>();

    /**
     * Creates properties with suite defaults enabled.
     */
    public ErrorCatalogProperties() {
    }

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public boolean isUseDefaults() {
        return useDefaults;
    }

    public void setUseDefaults(boolean useDefaults) {
        this.useDefaults = useDefaults;
    }

    public List<Entry> getEntries() {
        return entries;
    }

    public void setEntries(List<Entry> entries) {
        this.entries = entries;
    }

    /**
     * One catalog entry declared in configuration.
     */
    public static class Entry {
        private String code;
        private int status;
        private String defaultMessage;
        private ErrorSeverity severity = ErrorSeverity.MEDIUM;
        private boolean retryable;

        public String getCode() {
            return code;
        }

        public void setCode(String code) {
            this.code = code;
        }

        public int getStatus() {
            return status;
        }

        public void setStatus(int status) {
            this.status = status;
        }

        public String getDefaultMessage() {
            return defaultMessage;
        }

        public void setDefaultMessage(String defaultMessage) {
            this.defaultMessage = defaultMessage;
        }

        public ErrorSeverity getSeverity() {
            return severity;
        }

        public void setSeverity(ErrorSeverity severity) {
            this.severity = severity;
        }

        public boolean isRetryable() {
            return retryable;
        }

        public void setRetryable(boolean retryable) {
            this.retryable = retryable;
        }
    }
}
