package com.examcontest.qpc.dto.request;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class OptionsMetadataRequest {
    @NotBlank(message = "Master question code is required")
    private String masterQnCode;
}