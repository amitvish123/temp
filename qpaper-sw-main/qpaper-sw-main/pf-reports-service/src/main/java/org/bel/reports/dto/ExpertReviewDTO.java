package org.bel.reports.dto;

import lombok.Data;

@Data
public class ExpertReviewDTO {
    private Integer expertNumber;
    private String expertName;
    private String reviewText;
    private String recommendedOption;
    private String organisation;
    private Boolean isApproverRow = false;
}