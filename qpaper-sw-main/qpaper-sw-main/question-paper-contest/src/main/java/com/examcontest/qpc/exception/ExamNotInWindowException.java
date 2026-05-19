package com.examcontest.qpc.exception;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;


    @ResponseStatus(HttpStatus.FORBIDDEN)
    public class ExamNotInWindowException extends RuntimeException {
        public ExamNotInWindowException(String message) {
            super(message);
        }
    }

