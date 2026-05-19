// dto/export/QuestionApproverMappingExport.java
package com.examcontest.qpc.dto.export;

import lombok.Builder;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@Builder
public class QuestionApproverMappingExport {
    private Long id;
    private String masterQnCode;
    private String approverId;
    private String approverName;
    private String approverEmail;
    private LocalDateTime assignedDate;
}