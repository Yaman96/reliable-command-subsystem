package com.yaman.reliable.subsystem.core.payload;

/**
 * Migrates payload from an older {@code schemaVersion} to the next (chain applied by registry).
 */
@FunctionalInterface
public interface PayloadUpcaster {

    /**
     * @param fromVersion source schema version stored in DB
     * @param payload     JSON or binary as stored
     * @return migrated payload and new version (typically fromVersion + 1)
     */
    UpcastResult upcast(int fromVersion, byte[] payload);

    record UpcastResult(int toVersion, byte[] payload) {}
}
