package com.yaman.reliable.subsystem.core;

public class DuplicateIdempotencyKeyException extends CommandSubsystemException {

    public DuplicateIdempotencyKeyException(String message) {
        super(message);
    }
}
