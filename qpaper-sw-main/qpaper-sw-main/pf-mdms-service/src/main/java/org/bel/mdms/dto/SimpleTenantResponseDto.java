package org.bel.mdms.dto;

import java.util.UUID;

import org.bel.mdms.entity.AuditDetails;

import lombok.Data;

@Data
public class SimpleTenantResponseDto {
	private UUID uuid;
    private String name;
    private String description;
	private String code;
//	private String sbuCode;
	private String path;
    private AuditDetails auditDetails;
}
