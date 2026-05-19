package com.examcontest.qpc.dto.request;

import lombok.Data;

@Data
public class GetContestDetailDto {
    private String masterQnCode;
    private String examIdentifier;
}
