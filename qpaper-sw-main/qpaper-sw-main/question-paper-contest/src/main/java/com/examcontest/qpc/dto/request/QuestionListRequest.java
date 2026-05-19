
// KeyAnswerUploadRequest.java
package com.examcontest.qpc.dto.request;

import com.examcontest.qpc.dto.gatewayDto.RequestInfo;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class QuestionListRequest {
    @Valid
    @JsonProperty("requestInfo")
    private RequestInfo requestInfo;

    @NotBlank(message = "Subject is required")
    private String subject;

    @NotBlank(message = "examIdentifier is required")
    private String examIdentifier;


    // Both optional
    private String examName;
    private Integer examYear;
}