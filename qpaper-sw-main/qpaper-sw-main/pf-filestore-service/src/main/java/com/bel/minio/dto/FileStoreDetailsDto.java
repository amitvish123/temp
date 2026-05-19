package com.bel.minio.dto;

import java.util.List;
import java.util.UUID;

import com.fasterxml.jackson.annotation.JsonInclude;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public class FileStoreDetailsDto {
	
	private UUID fileStoreId;
	private String moduleCode;
	private String moduleId;
	private String accessType;
	private String reason;
	private String applicationNo;
	private String masterQnCode;
	private Integer fileCount;
	private Integer maxAllowedFileNumber;

	private List<String> accessToTenantRoles;
	private List<String> accessToUserInstances;
	
	private List<AccessToTenantUserRoles> accessToTenantUserRoles;
	
}
