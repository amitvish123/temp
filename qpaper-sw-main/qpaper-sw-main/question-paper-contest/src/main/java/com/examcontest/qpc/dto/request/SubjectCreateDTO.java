package com.examcontest.qpc.dto.request;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class SubjectCreateDTO {

    private Long id; // null for new subjects, populated for existing ones

    @NotBlank
    @Pattern(regexp = "^[a-zA-Z0-9 \\-\\.\\(\\)&,/|]+$",
             message = "Subject name must not contain special characters or scripts")
    private String name;

    @Pattern(regexp = "^[a-zA-Z0-9 \\-\\(\\)|_]*$",
             message = "Subject code must contain only letters, numbers, spaces, hyphens, parentheses, underscores or |")
    private String subjectCode;

    @Min(value = 1, message = "totalNoOfQuestions must be at least 1")
    @Max(value = 999, message = "totalNoOfQuestions must not exceed 999")
    private Integer totalNoOfQuestions;

    @Min(value = 1, message = "minExpertsToBeAssigned must be at least 1")
    @Max(value = 999, message = "minExpertsToBeAssigned must not exceed 999")
    private Integer minExpertsToBeAssigned;

    @Min(value = 1, message = "maximumExpertsAllowed must be at least 1")
    @Max(value = 999, message = "maximumExpertsAllowed must not exceed 999")
    private Integer maximumExpertsAllowed;


}
