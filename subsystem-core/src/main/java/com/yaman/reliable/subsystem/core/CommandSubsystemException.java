package com.yaman.reliable.subsystem.core;

/**
 * Base exception for the reliable command subsystem.
 */
public class CommandSubsystemException extends RuntimeException {

    public CommandSubsystemException(String message) {
        super(message);
    }

    public CommandSubsystemException(String message, Throwable cause) {
        super(message, cause);
    }
}
