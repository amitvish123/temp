package org.bel.userservice.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class UserTenantSelectionAuthDto {

	@Valid
	@NotNull
	private String token;
    
	@Valid
	@NotNull
	private String tenantId;
}
