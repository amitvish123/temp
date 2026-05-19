package org.bel.census.employee.util;

import java.util.Map;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@NoArgsConstructor
@AllArgsConstructor
public class ErrorResponse {
    @Setter @Getter
    private String code;
    @Setter @Getter
    private String message;
    @Setter @Getter
    private Map<String, String> errors;

    public ErrorResponse(String code, String message) {
        this.code = code;
        this.message = message;
    }
}
