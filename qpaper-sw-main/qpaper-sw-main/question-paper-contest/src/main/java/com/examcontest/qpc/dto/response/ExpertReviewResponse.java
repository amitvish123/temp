package com.examcontest.qpc.dto.response;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ExpertReviewResponse {
    private Long id;
    private String masterQnCode;
    private String expertName;
    private String expertEmail;
    private String reviewText;
    private String fileStoreId;
    private String fileName;
    private String recommendedOption;
    private String recommendedDecision;
    private LocalDateTime createdAt;
}