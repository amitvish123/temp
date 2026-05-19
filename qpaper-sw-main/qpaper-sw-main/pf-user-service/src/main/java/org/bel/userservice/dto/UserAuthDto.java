package org.bel.userservice.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class UserAuthDto {

	@Valid
	@NotNull
	private String username;
    
	@Valid
	@NotNull
	private String password;

	private String selectedTenantRoleName;
	
	@NotBlank(message = "captchaText is required")
	private String captchaText;

	@NotBlank(message = "captchaToken is required")
	private String captchaToken;
}
