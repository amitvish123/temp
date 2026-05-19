package com.examcontest.qpc.dto.request;

import com.examcontest.qpc.dto.gatewayDto.RequestInfo;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.Valid;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.UUID;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class UpdateRoleRequestDto {
    @Valid
    @JsonProperty("requestInfo")
    private RequestInfo requestInfo;
    @Valid
    @JsonProperty("uuid")
    private UUID uuid;
    @Valid
    @JsonProperty("roleIds")
    private List<String> roleIds;

    @Valid
    @JsonProperty("actionType")
    private String actionType;
}
