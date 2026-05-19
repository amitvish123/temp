// dto/export/ExamDataExport.java
package com.examcontest.qpc.dto.export;

import com.examcontest.qpc.entity.AuditDetails;
import lombok.Builder;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
public class ExamDataExport {
    private Long id;
    private String examName;
    private String examYear;
    private String examIdentifier;
    private LocalDate examDate;
    private LocalDateTime examContestStartTime;
    private LocalDateTime examContestEndTime;
    private String examCode;
    private String createdByUserStamp;
    private String updatedByUserStamp;
    private AuditDetails auditDetails;
    private List<SubjectExport> subjects;
}