package com.bel.minio.dto;

import com.bel.minio.entity.FileStoreAccessTenantUserRole;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.UUID;

/**
 * DTO for exporting/importing pf_filestore_acs_tenant_user_roles.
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

    public static FileStoreAccessTenantUserRoleExportDto fromEntity(FileStoreAccessTenantUserRole e) {
        return FileStoreAccessTenantUserRoleExportDto.builder()
                .uuid(e.getUuid())
                .tenantId(e.getTenantId())
                .roleId(e.getRoleId())
                .filestoreId(e.getFilestoreId())
                .build();
    }
}
