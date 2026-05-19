package com.examcontest.qpc.exception;

public class ContestAlreadySubmittedException extends RuntimeException {
    public ContestAlreadySubmittedException(String message) {
        super(message);
    }
}