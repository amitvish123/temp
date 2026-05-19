package com.examcontest.qpc.dto.response;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ApproverQuestionResponse {

    private Long id;
    private String masterQnCode;
    private String examName;
    private Integer setANum;
    private Integer examYear;
    private String questionText;
    private String englishFileStoreId;
    private String englishFileName;
    private String hindiFileStoreId;
    private String hindiFileName;
    private String keyAnswer;
    private String subjectName;
    private Long contestCount;           // submitted contests
    private Long expertReviewCount;
    private Boolean isResolved;

    // ── New: resolution details (all nullable) ─────────────────
    private String resolutionStatus;
    private String approverOption;         // "A", "B", ... or null
    private String remarks;
    private LocalDateTime resolvedAt;
    private String approverName;           // who resolved it
    private String fileStoreId;
    private String fileName;
}