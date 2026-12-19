package it.dlpm.springerrorcatalog.core;

import it.dlpm.springerrorcatalog.model.ErrorCatalogEntry;

import java.util.Optional;
import java.util.Set;

/**
 * Contract for resolving error metadata by code.
 */
public interface ErrorCatalog {

    /**
     * Finds catalog metadata by error code.
     *
     * @param code stable application error code
     * @return optional entry
     */
    Optional<ErrorCatalogEntry> findByCode(String code);

    /**
     * Finds catalog metadata by code and fails if missing.
     *
     * @param code stable application error code
     * @return catalog entry
     */
    default ErrorCatalogEntry getRequired(String code) {
        return findByCode(code)
                .orElseThrow(() -> new IllegalArgumentException("Unknown error code: " + code));
    }

    /**
     * Returns the set of available catalog codes.
     *
     * @return set of known codes
     */
    Set<String> codes();
}
