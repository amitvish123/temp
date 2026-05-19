package org.bel.interceptor.Exception.advice;

import org.bel.interceptor.model.CustomException;
import org.bel.interceptor.model.Error;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import lombok.extern.slf4j.Slf4j;

@RestControllerAdvice
@Slf4j
@Order(Ordered.LOWEST_PRECEDENCE)
@Configuration
public class RestExceptionHandler {
  
   @ExceptionHandler(CustomException.class)
   protected ResponseEntity<Object> CustomExceptionHandle(
		   CustomException ex) {
	   log.error("Exception caught in tracer ", ex);
	   Error error = Error.builder().code(ex.getCode()).message(ex.getMessage()).build();
       return new ResponseEntity<>(error, HttpStatus.BAD_REQUEST);
   }
   
}