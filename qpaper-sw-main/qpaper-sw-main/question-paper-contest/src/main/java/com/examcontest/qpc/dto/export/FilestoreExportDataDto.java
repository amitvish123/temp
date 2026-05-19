package com.examcontest.qpc.dto.export;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * Response shape from filestore GET /filestore/exportData?bucket=xyz (table data only).
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class FilestoreExportDataDto {
    private List<FileStoreDetailsExportDto> fileStoreDetails;
    private List<FileStoreAccessTenantUserRoleExportDto> fileStoreAccessTenantUserRoles;
}
