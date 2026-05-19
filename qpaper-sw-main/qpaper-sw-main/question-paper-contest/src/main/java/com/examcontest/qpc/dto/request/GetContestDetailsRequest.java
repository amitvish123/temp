package com.examcontest.qpc.dto.request;

import com.examcontest.qpc.dto.gatewayDto.RequestInfo;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonSetter;
import com.fasterxml.jackson.annotation.Nulls;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
public class GetContestDetailsRequest {

    @Valid
    @JsonProperty("requestInfo")
    private RequestInfo requestInfo;

    @NotBlank(message = "Master question code is required")
    private String masterQnCode;

    @Min(value = 0, message = "Page must be >= 0")
    @JsonSetter(nulls = Nulls.SKIP)
    private Integer page = 0;

    @Min(value = 1, message = "Size must be >= 1")
    @JsonSetter(nulls = Nulls.SKIP)
    private Integer size = 10;

    @JsonSetter(nulls = Nulls.SKIP)
    private String sortBy = "createdAt";

    @JsonSetter(nulls = Nulls.SKIP)
    private String sortDir = "DESC";
}