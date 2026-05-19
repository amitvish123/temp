package com.examcontest.qpc.dto.request;

import com.examcontest.qpc.dto.gatewayDto.RequestInfo;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class GetExpertQuestionsRequest {

    @Valid
    @JsonProperty("requestInfo")
    private RequestInfo requestInfo;

    @Email(message = "Invalid email format")
    private String expertEmail;

    //private String expertId; // UUID format

    // Custom validation can be added if needed to ensure at least one is present
}