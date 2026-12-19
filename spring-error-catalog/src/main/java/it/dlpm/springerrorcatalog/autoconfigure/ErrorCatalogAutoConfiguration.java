package it.dlpm.springerrorcatalog.autoconfigure;

import it.dlpm.springerrorcatalog.core.DefaultErrorCatalog;
import it.dlpm.springerrorcatalog.core.ErrorCatalog;
import it.dlpm.springerrorcatalog.core.MapBackedErrorCatalog;
import it.dlpm.springerrorcatalog.model.ErrorCatalogEntry;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.http.HttpStatus;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Auto-configuration for the shared error catalog.
 */
@AutoConfiguration
@ConditionalOnProperty(prefix = "error-catalog", name = "enabled", havingValue = "true", matchIfMissing = true)
@EnableConfigurationProperties(ErrorCatalogProperties.class)
public class ErrorCatalogAutoConfiguration {

    /**
     * Creates the catalog from defaults, configuration entries, and optional entry beans.
     *
     * @param properties catalog properties
     * @param customEntries optional application-provided entries
     * @return catalog bean
     */
    @Bean
    @ConditionalOnMissingBean
    public ErrorCatalog errorCatalog(ErrorCatalogProperties properties,
                                     ObjectProvider<ErrorCatalogEntry> customEntries) {
        Map<String, ErrorCatalogEntry> merged = new LinkedHashMap<>();
        if (properties.isUseDefaults()) {
            DefaultErrorCatalog.entries().forEach(entry -> merged.put(entry.code(), entry));
        }
        for (ErrorCatalogProperties.Entry configured : properties.getEntries()) {
            ErrorCatalogEntry entry = toEntry(configured);
            merged.put(entry.code(), entry);
        }
        customEntries.orderedStream().forEach(entry -> merged.put(entry.code(), entry));
        if (merged.isEmpty()) {
            throw new IllegalStateException("error-catalog has no entries: enable defaults or declare at least one entry");
        }
        return new MapBackedErrorCatalog(new ArrayList<>(merged.values()));
    }

    private static ErrorCatalogEntry toEntry(ErrorCatalogProperties.Entry configured) {
        return new ErrorCatalogEntry(
                configured.getCode(),
                HttpStatus.valueOf(configured.getStatus()),
                configured.getDefaultMessage(),
                configured.getSeverity(),
                configured.isRetryable()
        );
    }
}
