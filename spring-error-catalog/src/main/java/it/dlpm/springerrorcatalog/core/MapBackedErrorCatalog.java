package it.dlpm.springerrorcatalog.core;

import it.dlpm.springerrorcatalog.model.ErrorCatalogEntry;

import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * In-memory implementation of {@link ErrorCatalog}.
 */
public final class MapBackedErrorCatalog implements ErrorCatalog {

    private final Map<String, ErrorCatalogEntry> entries;

    /**
     * Creates a catalog from a collection of validated entries.
     *
     * @param entries source entries
     */
    public MapBackedErrorCatalog(Collection<ErrorCatalogEntry> entries) {
        if (entries == null || entries.isEmpty()) {
            throw new IllegalArgumentException("entries must not be empty");
        }

        Map<String, ErrorCatalogEntry> map = new LinkedHashMap<>();
        for (ErrorCatalogEntry entry : entries) {
            ErrorCatalogEntry previous = map.putIfAbsent(entry.code(), entry);
            if (previous != null) {
                throw new IllegalArgumentException("Duplicate error code: " + entry.code());
            }
        }
        this.entries = Collections.unmodifiableMap(map);
    }

    /**
     * Creates a catalog from a vararg list of entries.
     *
     * @param entries source entries
     * @return immutable in-memory catalog
     */
    public static MapBackedErrorCatalog of(ErrorCatalogEntry... entries) {
        if (entries == null || entries.length == 0) {
            throw new IllegalArgumentException("entries must not be empty");
        }
        return new MapBackedErrorCatalog(java.util.List.of(entries));
    }

    /**
     * Creates a catalog where later entries replace earlier ones with the same code.
     *
     * @param entries source entries, later wins on duplicate codes
     * @return immutable in-memory catalog
     */
    public static MapBackedErrorCatalog merging(java.util.Collection<ErrorCatalogEntry> entries) {
        if (entries == null || entries.isEmpty()) {
            throw new IllegalArgumentException("entries must not be empty");
        }
        Map<String, ErrorCatalogEntry> map = new LinkedHashMap<>();
        for (ErrorCatalogEntry entry : entries) {
            map.put(entry.code(), entry);
        }
        return new MapBackedErrorCatalog(map.values());
    }

    @Override
    public Optional<ErrorCatalogEntry> findByCode(String code) {
        if (code == null || code.isBlank()) {
            return Optional.empty();
        }
        return Optional.ofNullable(entries.get(code));
    }

    @Override
    public Set<String> codes() {
        return entries.keySet();
    }
}
