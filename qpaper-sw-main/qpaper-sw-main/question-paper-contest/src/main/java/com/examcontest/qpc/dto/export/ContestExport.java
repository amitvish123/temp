// dto/export/ContestExport.java
package com.examcontest.qpc.dto.export;

import com.examcontest.qpc.entity.AuditDetails;
import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
public class ContestExport {
    private Long id;
    private String masterQnCode;
    private String candidateName;
    private String candidatePhNum;
    private String candidateUrn;
    private String candidateApplnNum;
    private String candidateRollNum;
    private String candidateEmail;
    private Integer qnNum;
    private String set;
    private String keyAnswer;
    private String candidateOption;
    private String reason;
    private String examName;
    private Integer examYear;
    private String examIdentifier;
    private LocalDateTime examDate;
    private String subject;
    private Boolean isDraft;
    private String status;
    private LocalDateTime submittedAt;
    private LocalDateTime resolvedAt;
    private List<ContestFileExport> files;
    private AuditDetails auditDetails;
}