package com.examcontest.qpc.dto.request;

import com.examcontest.qpc.dto.gatewayDto.RequestInfo;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class AssignAdminToExamRequest {

    @Valid
    @JsonProperty("requestInfo")
    private RequestInfo requestInfo;

    @NotBlank(message = "Exam identifier is required")
    private String examIdentifier;

    @NotBlank(message = "Subject name is required")
    private String subjectName;

    @NotBlank(message = "Admin UUID is required")
    private String adminUuid;

}