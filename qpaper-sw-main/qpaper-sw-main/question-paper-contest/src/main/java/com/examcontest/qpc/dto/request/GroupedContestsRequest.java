package com.examcontest.qpc.dto.request;
import com.examcontest.qpc.dto.gatewayDto.RequestInfo;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class GroupedContestsRequest {

    @Valid
    @JsonProperty("requestInfo")
    private RequestInfo requestInfo;


    @NotBlank
    private String masterQnCode;

    @NotBlank
    private String option; // A/B/C/D


}
