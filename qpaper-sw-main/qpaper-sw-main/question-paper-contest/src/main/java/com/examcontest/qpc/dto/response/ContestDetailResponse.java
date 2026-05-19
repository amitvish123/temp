package com.examcontest.qpc.dto.response;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ContestDetailResponse {

    private String masterQnCode;

    private String questionText;

    private String englishQnFileStoreId;
    private String englishQnFileName;

    private String hindiQnFileStoreId;
    private String hindiQnFileName;

    private String examName;                       // optional
    private Integer examYear;
    private String subject;//  optional
    private String currentKeyAnswer;

    private List<ContestResponse> contests;

    private Map<String, Long> candidateOptionCounts;

    private String reviewText;
    private String recommendedOption;
    private String recommendedDecision;
    private String fileStoreId;
    private String fileName;
    private String remarks;
    private long totalContests;      // global non-draft count

    private int page;
    private int size;
    private boolean hasNext;
    private boolean hasPrevious;


    private List<ExpertReviewDetailResponse> expertReviews;

    // Add these fields to ContestDetailResponse class
    private boolean resolved;                   // true if resolution exists
    private ResolutionDetailResponse resolution; // null if not resolved

    // Optional: nested DTO for clean structure
    @Data
    @Getter
    public static class ResolutionDetailResponse {
        private String status;
        private String ReviewText;
        private String RecommendedOption;
        private String RecommendedDecision;
        private String approverOption;
        private String remarks;
        private Integer totalContestsResolved;
        private Integer totalReviewsResolved;
        private LocalDateTime resolvedAt;
        private String fileStoreId;
        private String fileName;

        // getters & setters (or Lombok @Data / @Getter)
    }
}