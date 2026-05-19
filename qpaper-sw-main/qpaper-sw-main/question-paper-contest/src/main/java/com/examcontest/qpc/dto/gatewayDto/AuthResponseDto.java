package com.examcontest.qpc.dto.gatewayDto;

import java.util.List;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class AuthResponseDto {
    private String token;
    private AuthUserDto userDetails;
    private String selectedTenantId;
    private List<String> selectedRoleIds;
    private boolean mobileOtpRequired;
    private boolean emailOtpRequired;
    private String maskedMobileNumber;
    private String maskedEmailId;

    private String message;

    private String messageCode;
    private long idleTimeout;
}
