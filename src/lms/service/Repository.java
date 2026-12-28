package lms.service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Function;
import java.util.function.Predicate;

/**
 * Generic in-memory repository keyed by an extracted String identifier.
 * Backed by LinkedHashMap so iteration preserves insertion order for UI tables.
 *
 * @param <T> domain entity type stored in this repository
 */
public class Repository<T> {
    private final Map<String, T> store = new LinkedHashMap<>();
    private final Function<T, String> idOf;

    /**
     * Creates a repository using the given function to extract each entity's ID.
     *
     * @param idOf function mapping an entity to its unique String ID
     */
    public Repository(Function<T, String> idOf) {
        this.idOf = Objects.requireNonNull(idOf, "ID extractor function cannot be null");
    }

    /**
     * Adds an entity to the repository, rejecting null or duplicate IDs.
     *
     * @param item entity to store
     * @throws IllegalArgumentException if item is null, its ID is blank, or the ID already exists
     */
    public void add(T item) {
        if (item == null) {
            throw new IllegalArgumentException("Item cannot be null");
        }
        String rawId = idOf.apply(item);
        if (rawId == null || rawId.isBlank()) {
            throw new IllegalArgumentException("ID cannot be blank");
        }
        String key = normalizeKey(rawId);
        if (store.containsKey(key)) {
            throw new IllegalArgumentException("Duplicate ID: '" + rawId.trim() + "' already exists");
        }
        store.put(key, item);
    }

    /**
     * Looks up an entity by ID (case-insensitive).
     *
     * @param id identifier to look up
     * @return Optional containing the matching entity, or empty if not found
     */
    public Optional<T> findById(String id) {
        if (id == null || id.isBlank()) {
            return Optional.empty();
        }
        return Optional.ofNullable(store.get(normalizeKey(id)));
    }

    /**
     * Checks whether an entity with the given ID is stored.
     *
     * @param id identifier to check
     * @return true if present
     */
    public boolean exists(String id) {
        return id != null && !id.isBlank() && store.containsKey(normalizeKey(id));
    }

    /**
     * Removes and returns the entity with the given ID, if present.
     *
     * @param id identifier to remove
     * @return Optional containing the removed entity, or empty if not found
     */
    public Optional<T> remove(String id) {
        if (id == null || id.isBlank()) {
            return Optional.empty();
        }
        return Optional.ofNullable(store.remove(normalizeKey(id)));
    }

    /**
     * Returns a defensive copy of all stored entities in insertion order.
     *
     * @return list copy of all entities
     */
    public List<T> findAll() {
        return new ArrayList<>(store.values());
    }

    /**
     * Filters stored entities using a stream and the supplied predicate.
     *
     * @param predicate condition each returned entity must satisfy
     * @return list of matching entities
     */
    public List<T> search(Predicate<T> predicate) {
        Objects.requireNonNull(predicate, "Search predicate cannot be null");
        return store.values().stream()
                .filter(predicate)
                .toList();
    }

    /**
     * Returns the number of entities in the repository.
     *
     * @return repository size
     */
    public int size() {
        return store.size();
    }

    private String normalizeKey(String id) {
        // Normalize case and whitespace so lookups and duplicate checks are consistent
        return id.trim().toLowerCase(Locale.ROOT);
    }
}
