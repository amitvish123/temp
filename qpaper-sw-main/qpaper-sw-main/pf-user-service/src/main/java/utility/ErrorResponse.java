package utility;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.util.Map;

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
