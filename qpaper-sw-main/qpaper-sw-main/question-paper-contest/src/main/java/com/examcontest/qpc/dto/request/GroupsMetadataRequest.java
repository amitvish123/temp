package com.examcontest.qpc.dto.request;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class GroupsMetadataRequest {
    @NotBlank(message = "Master question code is required")
    private String masterQnCode;

    @NotBlank(message = "Option is required")
    private String option;

}