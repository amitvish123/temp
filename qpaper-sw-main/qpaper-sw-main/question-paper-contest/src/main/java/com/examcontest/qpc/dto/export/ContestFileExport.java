// dto/export/ContestFileExport.java
package com.examcontest.qpc.dto.export;

import com.examcontest.qpc.entity.AuditDetails;
import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@Builder
public class ContestFileExport {
    private Long id;
    private String fileName;
    private String fileStoreId;
    private Long fileSize;
    private String fileType;
    private String source;
    private String author;
    private Integer pageNum;
    private LocalDateTime uploadedAt;
    private AuditDetails auditDetails;
}