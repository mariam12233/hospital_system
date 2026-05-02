package common;

/**
 * Interface that all manageable entities must implement.
 * Demonstrates interface usage.
 */
public interface Manageable {
    String getInfo();
    String toCSV();
    boolean isValid();
}