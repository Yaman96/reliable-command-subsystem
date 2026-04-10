package com.yaman.reliable.subsystem.core.payload;

/**
 * Stores payload bytes when inline column is too small or policy requires externalization.
 */
public interface PayloadStorage {

    /**
     * @param payload raw bytes (e.g. JSON UTF-8)
     * @return opaque reference to pass in {@code payloadRef} column
     */
    String store(byte[] payload);

    /**
     * @param ref value previously returned by {@link #store(byte[])}
     */
    byte[] load(String ref);

    void delete(String ref);
}
