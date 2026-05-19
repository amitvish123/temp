package org.bel.userservice.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.UUID;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class GetOtpResponseDto {
    String mobileOtp;

    String emailOtp;

    boolean mobileOtpVerified;

    boolean emailOtpVerified;

    AuthUserDto userDetails;

    String token;

    UUID selectedOrgId;
}
