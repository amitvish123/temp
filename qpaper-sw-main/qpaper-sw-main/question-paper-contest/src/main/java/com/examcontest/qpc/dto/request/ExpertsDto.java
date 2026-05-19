package com.examcontest.qpc.dto.request;

import jakarta.validation.constraints.NotBlank;
import lombok.*;

@Setter
@Getter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class ExpertsDto {


    private String expertName;

    @NotBlank(message = "Expert ID is required")
    private String expertId;

    private String expertEmail;
}