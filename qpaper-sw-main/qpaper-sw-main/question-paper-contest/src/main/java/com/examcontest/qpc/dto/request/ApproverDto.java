package com.examcontest.qpc.dto.request;

import jakarta.validation.constraints.NotBlank;
import lombok.*;

@Setter
@Getter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class ApproverDto {

    private String expertName;

    private String expertEmail;

    @NotBlank(message = "Expert ID is required")
    private String expertId;
}
