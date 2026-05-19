package com.examcontest.qpc.dto.request;

import com.examcontest.qpc.dto.gatewayDto.RequestInfo;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class ExamIdentifier {

    @Valid
    @JsonProperty("requestInfo")
    private RequestInfo requestInfo;

    @NotNull(message = "examIdentifier is required")
    private String examIdentifier;

}
