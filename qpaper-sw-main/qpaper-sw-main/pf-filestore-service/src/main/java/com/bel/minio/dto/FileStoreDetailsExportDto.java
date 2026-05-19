package com.bel.minio.dto;

import com.bel.minio.entity.AuditDetails;
import com.bel.minio.entity.FileStoreAccessTenantUserRole;
import com.bel.minio.entity.FileStoreDetails;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * DTO for exporting pf_filestore_dtls and pf_filestore_acs_tenant_user_roles (table data only).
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
    private String userIdMasterQnCode;
    private Integer fileCount;
    private AuditDetails auditDetails;
    private List<FileStoreAccessTenantUserRoleExportDto> fileStoreAccessTenantUserRoles;

    public static FileStoreDetailsExportDto fromEntity(FileStoreDetails e) {
        List<FileStoreAccessTenantUserRoleExportDto> roles = new ArrayList<>();
        if (e.getFileStoreAccessTenantUserRoleList() != null) {
            roles = e.getFileStoreAccessTenantUserRoleList().stream()
                    .map(FileStoreAccessTenantUserRoleExportDto::fromEntity)
                    .collect(Collectors.toList());
        }
        return FileStoreDetailsExportDto.builder()
                .uuid(e.getUuid())
                .filename(e.getFilename())
                .tenantId(e.getTenantId())
                .moduleId(e.getModuleId())
                .accessType(e.getAccessType())
                .reason(e.getReason())
                .applicationNo(e.getApplicationNo())
                .bucketName(e.getBucketName())
                .filePath(e.getFilePath())
                .userIdMasterQnCode(e.getUserIdMasterQnCode())
                .fileCount(e.getFileCount())
                .auditDetails(e.getAuditDetails())
                .fileStoreAccessTenantUserRoles(roles)
                .build();
    }
}
