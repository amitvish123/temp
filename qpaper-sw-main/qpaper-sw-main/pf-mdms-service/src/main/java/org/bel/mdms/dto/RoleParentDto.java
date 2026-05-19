package org.bel.mdms.dto;

import org.bel.mdms.entity.AuditDetails;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import lombok.Data;

@Data
@JsonIgnoreProperties(value = { "parentRole" })
public class RoleParentDto {
    private String id;
    private String name;
    private String description;
    private String type;
    private AuditDetails auditDetails;
}
