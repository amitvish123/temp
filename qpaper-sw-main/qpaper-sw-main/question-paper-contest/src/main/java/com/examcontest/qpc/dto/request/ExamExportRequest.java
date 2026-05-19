package com.examcontest.qpc.dto.request;

import com.examcontest.qpc.dto.gatewayDto.RequestInfo;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class ExamExportRequest {

    @Valid
    @JsonProperty("requestInfo")
    private RequestInfo requestInfo;

    @NotNull(message = "examYear is required")
    private Integer examYear;

    @NotBlank(message = "examIdentifier is required")
    private String examIdentifier;
    
    // Optional filters for contests included in the export
    // ISO-8601 local datetime string, e.g. 2024-01-02T15:04:05
    private String fromDate;
    private String toDate;

    // Optional subject filter (subject name or code)
    private String subject;
}
