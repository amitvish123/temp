package com.examcontest.qpc.dto.gatewayDto;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class GetUsersByRoleRequest {

    @Valid
    @JsonProperty("requestInfo")
    private RequestInfo requestInfo;

    @NotBlank(message = "Role must not be empty")
    private String role;
}