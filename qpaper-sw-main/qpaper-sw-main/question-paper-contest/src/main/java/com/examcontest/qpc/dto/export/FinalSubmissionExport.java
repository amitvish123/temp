package com.examcontest.qpc.dto.export;

import com.examcontest.qpc.entity.AuditDetails;
import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@Builder
public class FinalSubmissionExport {
    private Long id;
    private String acknowledgementNo;
    private String candidateName;
    private String candidateEmail;
    private String candidateUrn;
    private String examName;
    private String examIdentifier;
    private Integer examYear;
    private String subject;
    private String set;
    private Integer totalContestsSubmitted;
    private LocalDateTime submittedAt;
    private AuditDetails auditDetails;
}
