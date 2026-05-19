package com.examcontest.qpc.dto.response;

import com.examcontest.qpc.dto.request.ApproverDto;
import lombok.*;

import java.util.List;


@AllArgsConstructor
@NoArgsConstructor
@Builder
@Getter
@Setter
public class ApproverResponseDto {

    private String masterQnCode;
    private List<ApproverDto> approverDtos;
}
