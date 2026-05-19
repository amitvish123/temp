package com.examcontest.qpc.dto.request;

import com.examcontest.qpc.dto.gatewayDto.RequestInfo;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class ReasonGroupContestsRequest {
    @Valid
    @JsonProperty("requestInfo")
    private RequestInfo requestInfo;

    @NotBlank(message = "Group ID is required")
    private String groupId;

    @NotBlank(message = "Master question code is required")
    private String masterQnCode;

    @NotBlank(message = "Option is required")
    private String option;
}