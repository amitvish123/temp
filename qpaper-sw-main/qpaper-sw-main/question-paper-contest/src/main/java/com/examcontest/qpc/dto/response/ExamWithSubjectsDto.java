package com.examcontest.qpc.dto.response;

import com.examcontest.qpc.entity.Subject;
import lombok.AllArgsConstructor;
import lombok.Data;

import java.util.List;

@Data
@AllArgsConstructor
public class ExamWithSubjectsDto {

    private String examName;
    private Integer examYear;
    private List<Subject> subjects;
}
