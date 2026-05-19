package com.examcontest.qpc.dto.request;

import com.examcontest.qpc.dto.gatewayDto.RequestInfo;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import lombok.*;

import java.util.List;
import java.util.UUID;

@AllArgsConstructor
@NoArgsConstructor
@Builder
@Getter
@Setter
public class AssignmentDto {
    @Valid
    @JsonProperty("requestInfo")
    private RequestInfo requestInfo;

    @NotBlank(message = "Master question code is required.")
    private String masterQnCode;

    @NotBlank(message = "Subject code is required.")
    private String subjectCode;

    private List<ExpertsDto> expertsDtos;
}