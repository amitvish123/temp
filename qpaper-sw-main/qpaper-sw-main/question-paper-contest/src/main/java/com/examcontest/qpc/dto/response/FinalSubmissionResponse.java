package com.examcontest.qpc.dto.response;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class FinalSubmissionResponse {
    private String acknowledgementNo;
    private String candidateName;
    private String candidateEmail;
    private String candidateUrn;
    private String examName;
    private Integer examYear;
    private String subject;
    private Integer totalContestsSubmitted;
    private LocalDateTime submittedAt;
}