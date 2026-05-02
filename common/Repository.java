package common;

import java.util.*;
import java.util.function.Predicate;
import java.util.stream.Collectors;

/**
 * Generic in-memory repository – demonstrates generic types.
 *
 * @param <T> any type that implements Manageable
 */
public class Repository<T extends Manageable> {

    private final Map<String, T> store = new LinkedHashMap<>();

    /** Add or replace an item by key. */
    public void put(String key, T item) {
        store.put(key, item);
    }

    /** Retrieve by key. */
    public Optional<T> get(String key) {
        return Optional.ofNullable(store.get(key));
    }

    /** Remove by key. */
    public boolean remove(String key) {
        return store.remove(key) != null;
    }

    /** All items as an unmodifiable list. */
    public List<T> getAll() {
        return Collections.unmodifiableList(new ArrayList<>(store.values()));
    }

    /** Filter by predicate. */
    public List<T> filter(Predicate<T> predicate) {
        return store.values().stream()
                    .filter(predicate)
                    .collect(Collectors.toList());
    }

    /** Number of stored items. */
    public int size() { return store.size(); }

    /** Check existence. */
    public boolean contains(String key) { return store.containsKey(key); }
}