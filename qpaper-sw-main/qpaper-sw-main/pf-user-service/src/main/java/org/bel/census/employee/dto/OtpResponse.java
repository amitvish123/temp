package org.bel.census.employee.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class OtpResponse {

    private boolean mobileOtpVerified;

    private boolean emailOtpVerified;

    String token;

    String message;

    String messageCode;
}
