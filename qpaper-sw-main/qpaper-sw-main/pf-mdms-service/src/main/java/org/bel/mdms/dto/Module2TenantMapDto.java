package org.bel.mdms.dto;

import java.util.UUID;

import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Module2TenantMapDto {
	
	private UUID uuid;
	@NotNull(message = "Module ID must not be null.")
	private String moduleId;
	@NotNull(message = "Tenant ID must not be null.")
	private String tenantId;
	
	private boolean enable;
	
//	private String moduleCode;

}
