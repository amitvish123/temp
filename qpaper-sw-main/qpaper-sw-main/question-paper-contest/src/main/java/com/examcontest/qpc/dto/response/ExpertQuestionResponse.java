// ExpertQuestionResponse.java
package com.examcontest.qpc.dto.response;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ExpertQuestionResponse {
    private Long id;
    private String masterQnCode;
    private Integer setANum;
    private String examName;
    private Integer examYear;
    private String questionText;
    private String keyAnswer;
    private String subjectName;
    private String englishFileStoreId;
    private String hindiFileStoreId;
    private Long contestCount;
    private Boolean isAssignedToExpert;
    private Boolean isReviewed;

    private String reviewText;            // or null if not reviewed
    private String recommendedOption;     // e.g. "A", "B", null
    private String recommendedDecision;
    private String fileStoreId;
    private LocalDateTime reviewedAt;

}