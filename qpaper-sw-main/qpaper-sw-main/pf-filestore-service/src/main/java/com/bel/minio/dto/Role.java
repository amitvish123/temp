package com.bel.minio.dto;

import com.bel.minio.entity.AuditDetails;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Role {

	private String id;
	
	private String name;
	
	private String description;
	
	private String type;

	private Role parentRole;

	private AuditDetails auditDetails;

}