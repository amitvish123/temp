package com.examcontest.qpc.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ContestSummaryResponse {
    private String examName;
    private String examIdentifier;
    private String subject;
    private Integer totalQuestions;
    private Long questionsContested;
    private Long totalContests;
    private List<QuestionContestDetail> questions;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class QuestionContestDetail {
        private Integer questionNo;
        private String masterQnCode;
        private Long totalContests;
        private String keyAnswer;
        private Long optionA;
        private Long optionB;
        private Long optionC;
        private Long optionD;
        private Long optionN;
    }
}
