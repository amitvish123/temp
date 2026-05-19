package com.examcontest.qpc.dto.response;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ApproverContestResponse {
    private Long contestId;
    private String candidateName;
    private String candidateEmail;
    private String candidateOption;
    private String reason;
    private String source;
    private String author;
    private String fileName;
    private String fileStoreId;
    private String status;
    private LocalDateTime submittedAt;
}
