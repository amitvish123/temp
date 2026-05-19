package org.bel.mdms.dto;

import java.util.UUID;

import org.bel.mdms.entity.AuditDetails;

import lombok.Data;

@Data
public class RoleResponseDto {
	private String id;
    private String name;
    private String description;
    private String type;
    private RoleParentDto parentRole;
    private AuditDetails auditDetails;
    
}
