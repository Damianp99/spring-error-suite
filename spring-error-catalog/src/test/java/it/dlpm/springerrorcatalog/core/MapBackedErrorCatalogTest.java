package it.dlpm.springerrorcatalog.core;

import it.dlpm.springerrorcatalog.model.ErrorCatalogEntry;
import it.dlpm.springerrorcatalog.model.ErrorSeverity;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class MapBackedErrorCatalogTest {

    @Test
    void shouldFindEntryByCode() {
        MapBackedErrorCatalog catalog = new MapBackedErrorCatalog(List.of(
                entry("business.resource.not-found", HttpStatus.NOT_FOUND, ErrorSeverity.MEDIUM, false),
                entry("system.upstream-timeout", HttpStatus.GATEWAY_TIMEOUT, ErrorSeverity.HIGH, true)
        ));

        ErrorCatalogEntry found = catalog.getRequired("business.resource.not-found");

        assertThat(found.status()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(found.severity()).isEqualTo(ErrorSeverity.MEDIUM);
        assertThat(found.retryable()).isFalse();
    }

    @Test
    void shouldReturnEmptyWhenCodeIsUnknown() {
        MapBackedErrorCatalog catalog = MapBackedErrorCatalog.of(
                entry("validation.failed", HttpStatus.BAD_REQUEST, ErrorSeverity.LOW, false)
        );

        assertThat(catalog.findByCode("missing.code")).isEmpty();
        assertThat(catalog.findByCode("")).isEmpty();
        assertThat(catalog.findByCode(null)).isEmpty();
        assertThat(catalog.findByCode(" ")).isEmpty();
    }

    @Test
    void shouldRejectUnknownRequiredCode() {
        MapBackedErrorCatalog catalog = MapBackedErrorCatalog.of(
                entry("validation.failed", HttpStatus.BAD_REQUEST, ErrorSeverity.LOW, false)
        );

        assertThatThrownBy(() -> catalog.getRequired("missing.code"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Unknown error code");
    }

    @Test
    void shouldRejectNullOrEmptySources() {
        assertThatThrownBy(() -> new MapBackedErrorCatalog(null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("entries must not be empty");
        assertThatThrownBy(() -> new MapBackedErrorCatalog(List.of()))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("entries must not be empty");
        assertThatThrownBy(() -> MapBackedErrorCatalog.of())
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("entries must not be empty");
        assertThatThrownBy(() -> MapBackedErrorCatalog.of((ErrorCatalogEntry[]) null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("entries must not be empty");
        assertThatThrownBy(() -> MapBackedErrorCatalog.merging(null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("entries must not be empty");
        assertThatThrownBy(() -> MapBackedErrorCatalog.merging(List.of()))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("entries must not be empty");
    }

    @Test
    void mergingLetsLaterEntriesReplaceEarlierOnes() {
        ErrorCatalogEntry first = entry("business.conflict", HttpStatus.CONFLICT, ErrorSeverity.MEDIUM, false);
        ErrorCatalogEntry replacement = new ErrorCatalogEntry(
                "business.conflict", HttpStatus.CONFLICT, "replaced", ErrorSeverity.HIGH, true);

        MapBackedErrorCatalog catalog = MapBackedErrorCatalog.merging(List.of(first, replacement));

        assertThat(catalog.getRequired("business.conflict").defaultMessage()).isEqualTo("replaced");
        assertThat(catalog.getRequired("business.conflict").severity()).isEqualTo(ErrorSeverity.HIGH);
        assertThat(catalog.getRequired("business.conflict").retryable()).isTrue();
    }

    @Test
    void shouldRejectDuplicateCodes() {
        ErrorCatalogEntry first = entry("business.conflict", HttpStatus.CONFLICT, ErrorSeverity.MEDIUM, false);
        ErrorCatalogEntry duplicate = entry("business.conflict", HttpStatus.CONFLICT, ErrorSeverity.HIGH, true);

        assertThatThrownBy(() -> new MapBackedErrorCatalog(List.of(first, duplicate)))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Duplicate error code");
    }

    @Test
    void shouldExposeKnownCodes() {
        MapBackedErrorCatalog catalog = MapBackedErrorCatalog.of(
                entry("resource.not-found", HttpStatus.NOT_FOUND, ErrorSeverity.MEDIUM, false),
                entry("system.internal-error", HttpStatus.INTERNAL_SERVER_ERROR, ErrorSeverity.CRITICAL, false)
        );

        assertThat(catalog.codes())
                .containsExactly("resource.not-found", "system.internal-error");
    }

    private static ErrorCatalogEntry entry(String code,
                                           HttpStatus status,
                                           ErrorSeverity severity,
                                           boolean retryable) {
        return new ErrorCatalogEntry(code, status, "default-message", severity, retryable);
    }
}
