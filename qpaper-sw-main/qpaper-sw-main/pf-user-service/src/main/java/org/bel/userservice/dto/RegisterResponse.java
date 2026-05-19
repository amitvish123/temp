package org.bel.userservice.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class RegisterResponse {

    boolean mobileOtpVerified;

    boolean emailOtpVerified;

    String token;

    String message;

    String messageCode;
}
