package org.bel.mdms.dto;

import lombok.*;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DepartmentDto {
	private String id;

	private String description;

	private String parentTenantRole;
}
