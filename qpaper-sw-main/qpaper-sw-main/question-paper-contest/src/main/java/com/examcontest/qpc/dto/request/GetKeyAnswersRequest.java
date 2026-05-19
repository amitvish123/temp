// GetKeyAnswersRequest.java
package com.examcontest.qpc.dto.request;

import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class GetKeyAnswersRequest {
    @NotBlank(message = "Set is required")
    private String set;

    private String subject;
    private String examIdentifier;
    private String examYear;
}