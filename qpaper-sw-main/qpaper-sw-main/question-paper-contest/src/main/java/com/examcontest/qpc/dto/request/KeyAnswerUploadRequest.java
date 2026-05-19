// KeyAnswerUploadRequest.java
package com.examcontest.qpc.dto.request;

import com.examcontest.qpc.dto.gatewayDto.RequestInfo;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class KeyAnswerUploadRequest {
    @Valid
    @JsonProperty("requestInfo")
    private RequestInfo requestInfo;

    private String examName;


    private Integer examYear;


    private String subject;

    private String subjectCode;



    @NotBlank
    private String examIdentifier;

    @Valid
    @NotEmpty
    private List<KeyAnswerItem> keyAnswers;

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class KeyAnswerItem {
        private Integer qnNo;

        @NotBlank
        @Pattern(regexp = "^[ABCDX]$", message = "keyAnswer must be one of: A, B, C, D, X")
        private String keyAnswer;

        @NotNull
        @Positive(message = "setANo must be a positive number")
        private Integer setANo;

        @NotNull
        @Positive(message = "setBNo must be a positive number")
        private Integer setBNo;

        @NotNull
        @Positive(message = "setCNo must be a positive number")
        private Integer setCNo;

        @NotNull
        @Positive(message = "setDNo must be a positive number")
        private Integer setDNo;
    }
}