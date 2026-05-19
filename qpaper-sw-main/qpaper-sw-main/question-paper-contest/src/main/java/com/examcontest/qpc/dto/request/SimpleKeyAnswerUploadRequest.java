package com.examcontest.qpc.dto.request;

import com.examcontest.qpc.dto.gatewayDto.RequestInfo;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.List;

@Data
public class SimpleKeyAnswerUploadRequest {
    @Valid
    @JsonProperty("requestInfo")
    private RequestInfo requestInfo;
    @NotBlank
    private String examIdentifier;

    @NotBlank
    private String subjectCode;

    @NotEmpty
    private List<KeyAnswerItem> keyAnswers;

    @Data
    public static class KeyAnswerItem {
        @NotNull
        private Integer setANo;          // required

        @NotNull
        private String keyAnswer;

        private String qnText;// A/B/C/D
    }
}