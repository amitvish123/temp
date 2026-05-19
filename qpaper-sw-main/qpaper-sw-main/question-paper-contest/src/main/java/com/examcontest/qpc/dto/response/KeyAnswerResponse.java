package com.examcontest.qpc.dto.response;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class KeyAnswerResponse {
    private Integer qnNo;
    private String keyAnswer;
    private String masterQnCode;

    // Contest status for this candidate
    private String contestStatus; // null, "DRAFT", "PENDING", "RESOLVED"
    private Boolean hasContest;
}