package com.yaman.reliable.subsystem.core.payload;

/**
 * No-op external storage: callers should keep payload inline only.
 */
public final class InlinePayloadStorage implements PayloadStorage {

    @Override
    public String store(byte[] payload) {
        throw new UnsupportedOperationException("InlinePayloadStorage does not support external store");
    }

    @Override
    public byte[] load(String ref) {
        throw new UnsupportedOperationException("InlinePayloadStorage does not support load by ref");
    }

    @Override
    public void delete(String ref) {
        // no-op
    }
}
