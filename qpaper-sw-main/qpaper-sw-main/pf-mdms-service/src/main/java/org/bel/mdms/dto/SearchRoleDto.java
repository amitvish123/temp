package org.bel.mdms.dto;

import java.util.UUID;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SearchRoleDto {
	private RequestInfo requestInfo;
	private String roleId;
	private String name;
	private String path;
	private String type;
	private String tenantId;
	private String emailId;
	private Integer count;
	private Integer offset;
	
}
