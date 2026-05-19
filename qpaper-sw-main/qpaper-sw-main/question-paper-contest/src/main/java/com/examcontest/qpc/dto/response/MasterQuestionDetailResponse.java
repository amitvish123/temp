package com.examcontest.qpc.dto.response;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class MasterQuestionDetailResponse {
    // Basic information
    private Long id;
    private String masterQnCode;
    private String examName;
    private Integer examYear;
    private String questionText;
    private String keyAnswer;

    // Set numbers
    private Integer setANo;
    private Integer setBNo;
    private Integer setCNo;
    private Integer setDNo;

    // Subject information
    private String subjectName;
    private Long subjectId;

    // Contest statistics
    private Long totalContestsSubmitted;
    private Long totalDraftContests;
    private Long totalPendingContests;
    private Long totalResolvedContests;

    // Expert information
    private Long totalExpertReviews;
    private Integer assignedExpertsCount;
    private List<ExpertInfo> assignedExperts;
    private List<ApproverInfo>  approvers;
    // Approver information
    private String approverName;
    private String approverId;

    // Resolution information
    private Boolean isResolved;
    private String resolutionStatus;
    private String resolutionRemarks;

    // Timestamps
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;


    private String recommendedOption;
    private String recommendedDecision;

    private String approvedOption;
    private String approvedDecision;

    private String englishQnFileStoreId;
    private String hindiQnFileStoreId;

    private Boolean isFinalized;


    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ExpertInfo {
        private String expertId;    // Expert UUID
        private String expertName;  // Expert name
        private String email;       // Optional email (can be null)
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ApproverInfo {
        private String approverId;     // UUID string
        private String approverName;
        private String email;          // optional / can be null for now
    }

}