package org.bel.mdms.dto;

import java.util.List;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class TenantDto {

	private String Id;
	@NotBlank(message = "Tenant Name must not be empty.")
	private String name;
	@NotBlank(message = "Tenant description must not be empty.")
	private String description;
	private String code;
	private String parentTenant;
	@NotNull(message = "Role ID must not be null.")
	private String roleId;
	
//	private String path;
	
	private String tenantRolePath;
	private String parentTenantName;
	
	private List<String> roleIds;
	private List<String> parentTenantIds;

    private String parentTenantCode;
}
