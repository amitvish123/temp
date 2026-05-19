package com.examcontest.qpc.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ExamDataResponse {
    private Long id;
    private String examName;
    private String examYear;
    private String examIdentifier;
    private LocalDate examDate;
    private LocalDateTime examContestStartTime;
    private LocalDateTime examContestEndTime;
    private String examCode;
    private String expertReviewStatus;
    private List<SubjectResponseDto> subjects;
    private List<AdminSummaryDto> assignedAdmins;
}
