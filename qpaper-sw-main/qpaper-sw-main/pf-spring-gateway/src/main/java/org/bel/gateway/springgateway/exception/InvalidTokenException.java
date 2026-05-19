package org.bel.gateway.springgateway.exception;
public class InvalidTokenException extends CustomException { 
    /**
	 * 
	 */
	private static final long serialVersionUID = 1L;

	public InvalidTokenException(String code,String errorMessage) {
        super(code,errorMessage);
    }
}