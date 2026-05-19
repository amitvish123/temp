package com.examcontest.qpc.dto.export;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.UUID;

/**
 * Export DTO for pf_filestore_dtls (same shape as filestore service for JSON compatibility).
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class FileStoreDetailsExportDto {
    private UUID uuid;
    private String filename;
    private String tenantId;
    private String moduleId;
    private String accessType;
    private String reason;
    private String applicationNo;
    private String bucketName;
    private String filePath;
    private FilestoreAuditDetailsDto auditDetails;
    private List<FileStoreAccessTenantUserRoleExportDto> fileStoreAccessTenantUserRoles;
}
