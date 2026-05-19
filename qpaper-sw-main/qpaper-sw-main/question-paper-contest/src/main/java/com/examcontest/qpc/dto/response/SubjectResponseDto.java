package com.examcontest.qpc.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SubjectResponseDto {
    private Long id;
    private String name;
    private String subjectCode;
    private Integer totalNoOfQuestions;
    private Integer minExpertsToBeAssigned;
    private Integer maximumExpertsAllowed;
    private Long totalContests;
    private Long questionsContested;
    private AdminSummaryDto assignedAdmin;
}
