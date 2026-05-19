package org.bel.mdms.dto;

import java.util.UUID;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class AccessParamDto {
	private UUID uuid;
	private String resourceId;
	private String roleId;
	private Integer limit;
	private Integer offset;
}
