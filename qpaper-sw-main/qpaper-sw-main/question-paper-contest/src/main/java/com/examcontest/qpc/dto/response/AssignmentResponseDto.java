package com.examcontest.qpc.dto.response;

import com.examcontest.qpc.dto.request.ExpertsDto;
import lombok.*;

import java.util.List;
import java.util.UUID;

@AllArgsConstructor
@NoArgsConstructor
@Builder
@Getter
@Setter
public class AssignmentResponseDto {

    private String masterQnCode;
    private List<ExpertsDto> expertsDtos;
}