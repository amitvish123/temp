package com.examcontest.qpc.dto.response;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class QuestionResponse {
    private Long id;
    private String masterQnCode;
    private String examName;
    private Integer examYear;
    private String questionText;
    private String keyAnswer;
    private String subjectName;
    private Integer setANo;
    private Integer setBNo;
    private Integer setCNo;
    private Integer setDNo;
    private LocalDateTime createdAt;
}