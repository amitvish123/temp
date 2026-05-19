package com.examcontest.qpc.dto.export;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Mirrors filestore AuditDetails for export/import (createdBy, lastModifiedBy, createdTime, lastModifiedTime).
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class FilestoreAuditDetailsDto {
    private String createdBy;
    private String lastModifiedBy;
    private Long createdTime;
    private Long lastModifiedTime;
}
