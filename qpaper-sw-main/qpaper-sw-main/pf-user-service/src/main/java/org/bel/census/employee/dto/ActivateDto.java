package org.bel.census.employee.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Builder
@Data
@AllArgsConstructor
@NoArgsConstructor
public class ActivateDto {
	private String emailId;
	private String phoneNo;
	private String username;

	@NotNull(message = "Password must not be null")
	@Pattern(regexp = "^(?=.*[0-9])(?=.*[a-z])(?=.*[A-Z])(?=.*[@#$%^&+=!])(?=\\S+$).{8,16}$", message = "Password must be 8 to 16 characters long and contain at least one digit, one uppercase letter, one lowercase letter, and one special character")
	private String password;
}
