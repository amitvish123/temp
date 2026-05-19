package com.examcontest.qpc.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MyFinalSubmissionResponse {

    private String acknowledgementNo;
    private String candidateName;
    private String candidateEmail;
    private String candidateUrn;
    private String examName;
    private Integer examYear;
    private String set;
    private String subject;// optional - if stored
    private Integer totalContestsSubmitted;
    private LocalDateTime submittedAt;
    private Boolean hasSubmitted;           // true if record exists
}