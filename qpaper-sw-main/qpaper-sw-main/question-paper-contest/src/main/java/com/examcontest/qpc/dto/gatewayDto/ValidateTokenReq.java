package com.examcontest.qpc.dto.gatewayDto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class ValidateTokenReq {
    RequestInfo requestInfo; //must pass Auth Token
}
