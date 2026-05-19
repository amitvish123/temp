package org.bel.gateway.springgateway.exception;
public class RateLimitRequestException extends RuntimeException {

  public RateLimitRequestException(String message) {
    super(message);
  }
}