package com.examcontest.qpc.dto.response;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

@Data
public class ExamResult {
    @JsonProperty("exam_code")
    private String examCode;
    private String status;
    private EncryptedEnvelope data;
}
