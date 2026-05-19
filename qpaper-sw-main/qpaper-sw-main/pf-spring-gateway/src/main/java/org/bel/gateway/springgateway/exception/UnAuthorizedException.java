package org.bel.gateway.springgateway.exception;

public class UnAuthorizedException extends CustomException {
	 public UnAuthorizedException(String code, String message) {
		    super(code,message);
		  }
}
