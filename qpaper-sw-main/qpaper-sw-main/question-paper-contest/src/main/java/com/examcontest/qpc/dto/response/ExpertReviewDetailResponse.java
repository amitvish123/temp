package com.examcontest.qpc.dto.response;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ExpertReviewDetailResponse {
    private Long id;
    private String masterQnCode;
    private String expertId;
    private String reviewText;
    private String recommendedOption;
    private LocalDateTime createdAt;
}