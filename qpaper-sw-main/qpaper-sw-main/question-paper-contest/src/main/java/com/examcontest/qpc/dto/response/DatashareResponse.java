package com.examcontest.qpc.dto.response;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

import java.util.List;

@Data
public class DatashareResponse {
    @JsonProperty("results_by_exam")
    private List<ExamResult> resultsByExam;
}
