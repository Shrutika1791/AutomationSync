package com.capstone.docsync;

public final class RepositoryAccessException extends Exception {
    public RepositoryAccessException(String message) {
        super(message);
    }

    public RepositoryAccessException(String message, Throwable cause) {
        super(message, cause);
    }
}
