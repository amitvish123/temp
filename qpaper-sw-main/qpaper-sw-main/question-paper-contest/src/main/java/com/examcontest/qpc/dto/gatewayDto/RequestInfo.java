package com.examcontest.qpc.dto.gatewayDto;

import com.fasterxml.jackson.annotation.JsonProperty;

import jakarta.validation.Valid;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class RequestInfo {
    @Valid
    @JsonProperty("authToken")
    private String authToken;
    private UserInfo userInfo;
}
