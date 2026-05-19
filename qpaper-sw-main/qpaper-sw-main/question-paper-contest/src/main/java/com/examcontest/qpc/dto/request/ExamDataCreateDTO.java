package com.examcontest.qpc.dto.request;

import com.examcontest.qpc.dto.gatewayDto.RequestInfo;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.persistence.Column;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ExamDataCreateDTO {

    @Valid
    @JsonProperty("requestInfo")
    private RequestInfo requestInfo;
    @NotBlank
    @Pattern(regexp = "^[a-zA-Z0-9 \\-\\.\\(\\)&,/]+$",
             message = "examName must not contain special characters or scripts")
    private String examName;

    @NotBlank
    @Pattern(regexp = "^[0-9]{4}$",
             message = "examYear must be a valid 4-digit year")
    private String examYear;

    @NotBlank
    @Pattern(regexp = "^[a-zA-Z0-9\\-_]+$",
             message = "examIdentifier must contain only alphanumeric characters, hyphens, or underscores")
    private String examIdentifier;

    private LocalDateTime examContestStartTime;

    private LocalDateTime examContestEndTime;

    private LocalDate examDate;

    @Pattern(regexp = "^[a-zA-Z0-9\\-_]*$",
             message = "examCode must contain only alphanumeric characters, hyphens, or underscores")
    private String examCode;

    @Pattern(regexp = "^(PENDING|COMPLETED)$",
             message = "expertReviewStatus must be PENDING or COMPLETED")
    private String expertReviewStatus;

    @Valid
    private List<SubjectCreateDTO> subjects = new ArrayList<>();
}
