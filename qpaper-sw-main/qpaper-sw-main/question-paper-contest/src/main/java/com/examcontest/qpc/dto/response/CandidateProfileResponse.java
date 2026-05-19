package com.examcontest.qpc.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CandidateProfileResponse {

    // Candidate personal info (from CandidateUserClaims)
    private String name;
    private String urn;
    private String email;
    private String phoneNumber;
    private String applicationNumber;
    private String rollNumber;

    // Exam details — one entry per exam, with subjects from DB
    private List<ExamDetail> examDetails;

    // Overall contest stats across all exams
    private CandidateStats stats;
    private ContestStatus contestStatus;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ExamDetail {
        private String examCode;
        private String examYear;
        private String examIdentifier; // examCode-examYear
        private String examName;       // from DB (ExamData.examName)
        private List<String> subjects;
        private List<String> subjectCodes;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class CandidateStats {
        private Integer totalContestsSubmitted;
        private Integer draftContests;
        private LocalDateTime lastSubmissionDate;
        private Integer totalQuestionsContested;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ContestStatus {
        private Boolean hasActiveDraft;
        private Boolean canSubmitMore;
        private Integer remainingSubmissions;
        private LocalDateTime contestDeadline;
    }
}
