package org.bel.mdms.dto;

import java.util.UUID;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class RoleDto {

	private String id;
	@NotBlank(message = "Role Name must not be empty")
	@Pattern(regexp = "^[A-Z_]{1,254}$", message = "Invalid Role Name.")
	private String name;
	@NotBlank(message = "Role Description must not be empty.")
	private String description;
	@NotBlank(message = "Role Type must not be empty")
	@Pattern(regexp = "^(USER|TENANT)$", message = "Role Type must be 'USER' or 'TENANT'.")
	private String type;
//	private UUID parentRole;
	
	private String parentRoleId;
	private String path;
}
