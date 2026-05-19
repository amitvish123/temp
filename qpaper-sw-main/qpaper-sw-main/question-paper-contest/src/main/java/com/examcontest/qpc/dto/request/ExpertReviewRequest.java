package com.examcontest.qpc.dto.request;

import com.examcontest.qpc.dto.gatewayDto.RequestInfo;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ExpertReviewRequest {

    @Valid
    @JsonProperty("requestInfo")
    private RequestInfo requestInfo;

    @NotNull
    private String masterQnCode;

    private String expertName;

    @Email(message = "Invalid email format")
    private String expertEmail;

    private String expertId;

    private String fileStoreId;

    private String  fileName;

    @Pattern(regexp = "^(A|B|C|D|DROP)$", message = "recommendedOption must be one of: A, B, C, D, DROP")
    private String recommendedOption;

    @NotBlank(message = "recommendedDecision is required")
    @Pattern(regexp = "^(NO_CHANGE|CHANGE_KEY|DROP)$", message = "recommendedDecision must be one of: NO_CHANGE, CHANGE_KEY, DROP")
    private String recommendedDecision;

    private Boolean declaration;// UUID format




    private String reviewText;

}