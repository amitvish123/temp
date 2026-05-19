package com.examcontest.qpc.dto.request;

import com.examcontest.qpc.dto.gatewayDto.RequestInfo;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class QuestionUploadRequest {

    @Valid
    @JsonProperty("requestInfo")
    private RequestInfo requestInfo;

    @NotBlank
    private String examName;

    @NotNull
    private Integer examYear;

    @NotBlank
    private String subject;

    @NotBlank
    private String examIdentifier;



    private List<QuestionItem> questions;

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class QuestionItem {
        private Integer setANo;
        private Integer setBNo;
        private Integer setCNo;
        private Integer setDNo;
        private String question;
        private String keyAnswer;

        // Expert assignment - UPDATED to accept expert objects
        private List<ExpertInfo> experts;  // CHANGED: Now accepts expert objects with UUID and name

        // Approver assignment
        private List<String> approverEmails;
        private List<Long> approverIds;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ExpertInfo {
        @NotBlank
        private String expertId;    // Expert UUID

        private String expertName;  // Expert name
    }
}