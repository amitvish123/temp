package org.bel.mdms.dto;

import java.util.UUID;

import jakarta.validation.constraints.NotNull;
import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class ResourceAccessDto {

	private UUID uuid;
	
	@NotNull(message = "Resource ID must not be null.")
	private String resourceId;
	
	@NotNull(message = "Role ID must not be null.")
	private String roleId;
	
//	private String resourceCode;
//	private String rolePath;
}
