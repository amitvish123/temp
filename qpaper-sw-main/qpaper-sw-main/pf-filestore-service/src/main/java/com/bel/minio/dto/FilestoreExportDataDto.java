package com.bel.minio.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * Response for GET /filestore/exportData?bucket=xyz — table data for import/export.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class FilestoreExportDataDto {

    private List<FileStoreDetailsExportDto> fileStoreDetails;
    private List<FileStoreAccessTenantUserRoleExportDto> fileStoreAccessTenantUserRoles;
}
