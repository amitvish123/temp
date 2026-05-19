package com.examcontest.qpc.security;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CandidateUserClaims {

    // From first NIC API (URN-only JWT)
    private String urn;

    // From datashare (common across all exams — taken from first result)
    private String name;              // NAME
    private String applicationNumber; // FORM_NO
    private String rollNumber;        // ROLL_NO

    // To be provided by NIC later — null until available
    private String email;
    private String phoneNumber;

    // One entry per exam from datashare results
    private List<ExamDetail> examDetails;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ExamDetail {
        private String examCode;       // EXAM_CODE as-is
        private String examYear;       // YEAR
        private String examIdentifier; // examCode-examYear (e.g. CDSI-2026)
    }
}
