// AdminDecisionRequest.java
package com.examcontest.qpc.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class AdminDecisionRequest {
    @NotNull
    private Long masterQnId;

    @NotBlank
    private String status;

    private String finalAnswer;
    private String remarks;
}