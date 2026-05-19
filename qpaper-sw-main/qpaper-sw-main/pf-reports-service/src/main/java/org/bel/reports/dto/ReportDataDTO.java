package org.bel.reports.dto;

import lombok.Data;
import java.time.LocalDate;
import java.util.List;

@Data
public class ReportDataDTO {
    private String masterQnCode;
    private String examName;
    private String examIdentifier;
    private String paper;
    private LocalDate examDate;
    private Integer setANo;
    private Integer setBNo;
    private Integer setCNo;
    private Integer setDNo;
    private String provisionalAnswerKey;
    private Long totalRepresentations;
    private Long supportingDocuments;
    private List<ExpertReviewDTO> expertReviews;
    private String finalAnswerKey;
    private String finalDecision;
    private Boolean noRepresentationCase;
}