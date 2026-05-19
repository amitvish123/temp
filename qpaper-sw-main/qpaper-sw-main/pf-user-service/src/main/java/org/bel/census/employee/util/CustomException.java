package org.bel.census.employee.util;

import java.util.Map;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.Getter;
import lombok.Setter;

@Data
@AllArgsConstructor
public class CustomException extends RuntimeException{

	private static final long serialVersionUID = 1L;

	@Getter @Setter
	private String code;
	@Getter @Setter
	private String message;
	@Getter @Setter
	private Map<String, String> errors;

	public CustomException() {
		super();
	}
	public CustomException(String code, String message) {
		super();
		this.code = code;
		this.message = message;
	}
	public CustomException(Map<String, String> errors) {
		super();
		this.message = errors.toString();
		this.errors = errors;
	}

}
