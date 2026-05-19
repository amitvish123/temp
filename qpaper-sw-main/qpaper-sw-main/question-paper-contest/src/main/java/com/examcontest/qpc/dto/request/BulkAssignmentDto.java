package com.examcontest.qpc.dto.request;

import com.examcontest.qpc.dto.gatewayDto.RequestInfo;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import lombok.*;

import java.util.List;

/**
 * Request payload for bulk-assigning the same set of experts to multiple
 * master questions in a single call. Reuses the per-question
 * {@link AssignmentDto} flow internally on the service side.
 */
@AllArgsConstructor
@NoArgsConstructor
@Builder
@Getter
@Setter
public class BulkAssignmentDto {

    @Valid
    @JsonProperty("requestInfo")
    private RequestInfo requestInfo;

    @NotEmpty(message = "At least one master question code is required.")
    private List<String> masterQnCodes;

    private String subjectCode;

    private List<ExpertsDto> expertsDtos;
}
