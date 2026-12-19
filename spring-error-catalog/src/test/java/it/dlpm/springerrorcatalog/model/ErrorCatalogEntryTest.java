package it.dlpm.springerrorcatalog.model;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.http.HttpStatus;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ErrorCatalogEntryTest {

    @Test
    void acceptsValidEntry() {
        ErrorCatalogEntry entry = new ErrorCatalogEntry(
                "business.resource.not-found",
                HttpStatus.NOT_FOUND,
                "The requested resource was not found",
                ErrorSeverity.MEDIUM,
                false
        );

        assertThat(entry.code()).isEqualTo("business.resource.not-found");
        assertThat(entry.status()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(entry.retryable()).isFalse();
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" ", "\t"})
    void rejectsBlankCode(String code) {
        assertThatThrownBy(() -> new ErrorCatalogEntry(
                code, HttpStatus.BAD_REQUEST, "message", ErrorSeverity.LOW, false))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("code must not be blank");
    }

    @Test
    void rejectsNullStatus() {
        assertThatThrownBy(() -> new ErrorCatalogEntry(
                "validation.failed", null, "message", ErrorSeverity.LOW, false))
                .isInstanceOf(NullPointerException.class)
                .hasMessageContaining("status must not be null");
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" "})
    void rejectsBlankDefaultMessage(String message) {
        assertThatThrownBy(() -> new ErrorCatalogEntry(
                "validation.failed", HttpStatus.BAD_REQUEST, message, ErrorSeverity.LOW, false))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("defaultMessage must not be blank");
    }

    @Test
    void rejectsNullSeverity() {
        assertThatThrownBy(() -> new ErrorCatalogEntry(
                "validation.failed", HttpStatus.BAD_REQUEST, "message", null, false))
                .isInstanceOf(NullPointerException.class)
                .hasMessageContaining("severity must not be null");
    }
}
