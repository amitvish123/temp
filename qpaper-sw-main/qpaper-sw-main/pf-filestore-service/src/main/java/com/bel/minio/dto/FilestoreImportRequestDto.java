package com.bel.minio.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * Request body for POST /filestore/importData — upsert pf_filestore_dtls and pf_filestore_acs_tenant_user_roles.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class FilestoreImportRequestDto {

    private List<FileStoreDetailsExportDto> fileStoreDetails;
    private List<FileStoreAccessTenantUserRoleExportDto> fileStoreAccessTenantUserRoles;
}
