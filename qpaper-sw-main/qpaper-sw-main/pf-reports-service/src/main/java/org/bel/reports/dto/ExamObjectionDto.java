package org.bel.reports.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

import java.time.LocalDate;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ExamObjectionDto {

    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd")
    private LocalDate startDate;

    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd")
    private LocalDate endDate;

    private String examIdentifier;
    private String subject;

    // New fields for question selection
    private String selectionType; // "ALL", "SINGLE", "MULTIPLE"
    @Positive(message = "singleQuestionNum must be a positive number")
    private Integer singleQuestionNum; // For single question selection
    private List<Integer> questionNums; // For multiple questions selection

    private String reportType;

    private boolean attachAttachments;


    //Report 3
    private Long subjectId;

    private String examName;

    /** Maximum marks for the exam */
    @PositiveOrZero(message = "maxMarks must be zero or a positive value")
    private Float maxMarks;
}

