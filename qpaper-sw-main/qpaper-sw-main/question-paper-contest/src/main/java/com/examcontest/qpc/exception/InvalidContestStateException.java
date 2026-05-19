package com.examcontest.qpc.exception;

public class InvalidContestStateException extends RuntimeException {
    public InvalidContestStateException(String message) {
        super(message);
    }
}