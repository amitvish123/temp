package com.examcontest.qpc.exception;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

@ResponseStatus(HttpStatus.BAD_REQUEST)
public class ValidationNumberOfExperts extends RuntimeException {

    public ValidationNumberOfExperts(String message) {
        super(message);
    }
}