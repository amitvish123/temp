package org.bel.userservice.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class GetOtp {


    @Pattern(regexp = "^\\+?\\d{1,3}?[-.\\s]?\\(?(\\d{1,4})\\)?[-.\\s]?\\d{1,4}[-.\\s]?\\d{1,4}[-.\\s]?\\d{1,9}$", message = "Invalid phone number format")
    private String phoneNo;


    @Pattern(regexp = "^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$", message = "Invalid email format")
    private String emailId;
    
    @Pattern(regexp = "^[a-zA-Z0-9][a-zA-Z0-9._-]{2,99}$", message = "Username must start with a letter or number, and can include letters, numbers, underscores, and hyphens. Length must be between 3 and 30 characters.")
	private String username;
    
}
