package com.examcontest.qpc.dto.request;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class ExamFlushDto {
    @NotBlank(message = "examIdentifier is required")
    private String examIdentifier;

    @NotBlank(message = "confirmationPhrase is required")
    private String confirmationPhrase;
}