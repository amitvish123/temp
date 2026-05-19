package com.examcontest.qpc.dto.request;

import com.examcontest.qpc.dto.gatewayDto.RequestInfo;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.Valid;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;


@Data
@NoArgsConstructor
@AllArgsConstructor
public class GroupContestsRequest {

    @Valid
    @JsonProperty("requestInfo")
    private RequestInfo requestInfo;

    private String groupId;

    private String masterQnCode;

    // Used when fetching contests by option
    private String option;
}