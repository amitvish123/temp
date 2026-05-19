package com.examcontest.qpc.exception;

public class InvalidNonceException extends RuntimeException {

    public InvalidNonceException(String message) {
        super(message);
    }

    public InvalidNonceException(String message, Throwable cause) {
        super(message, cause);
    }
}

