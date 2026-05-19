package org.bel.mdms.dto;

import java.util.List;
import java.util.UUID;

import org.bel.mdms.entity.AuditDetails;

import lombok.Data;

@Data
public class TenantResponseDto {
	private UUID uuid;
    private String name;
    private String description;
    private String code;
    private String path;
    private List<RoleResponseDto> tenant2RoleMap;
    private List<Tenant2TenantResponseDto> tenant2TenantMap;
    private AuditDetails auditDetails;
}
