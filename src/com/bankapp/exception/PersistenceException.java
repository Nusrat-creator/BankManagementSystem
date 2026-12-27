package com.bankapp.exception;

/** Indicates an unexpected database or persistence-layer failure. */
public class PersistenceException extends RuntimeException {
    private static final long serialVersionUID = 1L;

    public PersistenceException(String message, Throwable cause) {
        super(message, cause);
    }
}
