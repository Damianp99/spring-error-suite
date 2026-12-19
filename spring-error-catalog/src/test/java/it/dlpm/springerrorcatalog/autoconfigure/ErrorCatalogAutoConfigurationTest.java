package it.dlpm.springerrorcatalog.autoconfigure;

import it.dlpm.springerrorcatalog.core.ErrorCatalog;
import it.dlpm.springerrorcatalog.model.ErrorCatalogEntry;
import it.dlpm.springerrorcatalog.model.ErrorSeverity;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.http.HttpStatus;

import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class ErrorCatalogAutoConfigurationTest {

    private final ApplicationContextRunner contextRunner = new ApplicationContextRunner()
            .withConfiguration(AutoConfigurations.of(ErrorCatalogAutoConfiguration.class));

    @Test
    void createsDefaultCatalog() {
        contextRunner.run(context -> {
            assertThat(context).hasSingleBean(ErrorCatalog.class);
            ErrorCatalog catalog = context.getBean(ErrorCatalog.class);
            assertThat(catalog.getRequired("business.resource.not-found").status()).isEqualTo(HttpStatus.NOT_FOUND);
        });
    }

    @Test
    void configurationEntryOverridesDefault() {
        contextRunner
                .withPropertyValues(
                        "error-catalog.entries[0].code=business.resource.not-found",
                        "error-catalog.entries[0].status=410",
                        "error-catalog.entries[0].default-message=Gone",
                        "error-catalog.entries[0].severity=HIGH",
                        "error-catalog.entries[0].retryable=false"
                )
                .run(context -> {
                    ErrorCatalogEntry entry = context.getBean(ErrorCatalog.class)
                            .getRequired("business.resource.not-found");
                    assertThat(entry.status()).isEqualTo(HttpStatus.GONE);
                    assertThat(entry.defaultMessage()).isEqualTo("Gone");
                    assertThat(entry.severity()).isEqualTo(ErrorSeverity.HIGH);
                });
    }

    @Test
    void backsOffWhenCatalogBeanExists() {
        ErrorCatalog custom = new ErrorCatalog() {
            @Override
            public Optional<ErrorCatalogEntry> findByCode(String code) {
                return Optional.empty();
            }

            @Override
            public Set<String> codes() {
                return Set.of();
            }
        };
        contextRunner.withBean(ErrorCatalog.class, () -> custom)
                .run(context -> assertThat(context.getBean(ErrorCatalog.class)).isSameAs(custom));
    }

    @Test
    void disabledCatalogDoesNotCreateBean() {
        contextRunner.withPropertyValues("error-catalog.enabled=false")
                .run(context -> assertThat(context).doesNotHaveBean(ErrorCatalog.class));
    }

    @Test
    void customEntryBeanOverridesDefaults() {
        contextRunner.withBean(ErrorCatalogEntry.class, () -> new ErrorCatalogEntry(
                        "business.resource.not-found",
                        HttpStatus.GONE,
                        "Gone",
                        ErrorSeverity.CRITICAL,
                        false
                ))
                .run(context -> {
                    ErrorCatalogEntry entry = context.getBean(ErrorCatalog.class)
                            .getRequired("business.resource.not-found");
                    assertThat(entry.status()).isEqualTo(HttpStatus.GONE);
                    assertThat(entry.severity()).isEqualTo(ErrorSeverity.CRITICAL);
                });
    }

    @Test
    void failsWhenDefaultsAreDisabledAndNoEntriesExist() {
        contextRunner.withPropertyValues("error-catalog.use-defaults=false")
                .run(context -> assertThat(context).hasFailed());
    }

    @Test
    void loadsOnlyConfiguredEntriesWhenDefaultsAreDisabled() {
        contextRunner
                .withPropertyValues(
                        "error-catalog.use-defaults=false",
                        "error-catalog.entries[0].code=business.conflict",
                        "error-catalog.entries[0].status=409",
                        "error-catalog.entries[0].default-message=Conflict",
                        "error-catalog.entries[0].severity=MEDIUM",
                        "error-catalog.entries[0].retryable=false"
                )
                .run(context -> {
                    ErrorCatalog catalog = context.getBean(ErrorCatalog.class);
                    assertThat(catalog.codes()).containsExactly("business.conflict");
                    assertThat(catalog.findByCode("business.resource.not-found")).isEmpty();
                });
    }
}
