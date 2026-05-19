package com.examcontest.qpc.dto.export;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.UUID;

/**
 * Export DTO for pf_filestore_acs_tenant_user_roles (same shape as filestore service).
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class FileStoreAccessTenantUserRoleExportDto {
    private UUID uuid;
    private String tenantId;
    private String roleId;
    private UUID filestoreId;
}
