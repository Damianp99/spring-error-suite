package it.dlpm.springerrorcatalog.autoconfigure;

import it.dlpm.springerrorcatalog.model.ErrorSeverity;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class ErrorCatalogPropertiesTest {

    @Test
    void defaultsEnableCatalogAndSuiteEntries() {
        ErrorCatalogProperties properties = new ErrorCatalogProperties();

        assertThat(properties.isEnabled()).isTrue();
        assertThat(properties.isUseDefaults()).isTrue();
        assertThat(properties.getEntries()).isEmpty();
    }

    @Test
    void settersOverrideDefaultsAndEntries() {
        ErrorCatalogProperties properties = new ErrorCatalogProperties();
        ErrorCatalogProperties.Entry entry = new ErrorCatalogProperties.Entry();
        entry.setCode("business.conflict");
        entry.setStatus(409);
        entry.setDefaultMessage("Conflict");
        entry.setSeverity(ErrorSeverity.HIGH);
        entry.setRetryable(true);

        properties.setEnabled(false);
        properties.setUseDefaults(false);
        properties.setEntries(List.of(entry));

        assertThat(properties.isEnabled()).isFalse();
        assertThat(properties.isUseDefaults()).isFalse();
        assertThat(properties.getEntries()).containsExactly(entry);
        assertThat(entry.getCode()).isEqualTo("business.conflict");
        assertThat(entry.getStatus()).isEqualTo(409);
        assertThat(entry.getDefaultMessage()).isEqualTo("Conflict");
        assertThat(entry.getSeverity()).isEqualTo(ErrorSeverity.HIGH);
        assertThat(entry.isRetryable()).isTrue();
    }
}
