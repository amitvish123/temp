package org.bel.gateway.springgateway.exception;
import java.util.Map;

import lombok.Data;
import lombok.Getter;
import lombok.Setter;

@Data
public class CustomException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    @Setter @Getter
    private String code;
    @Setter @Getter
    private String message;
    @Setter @Getter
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
