package org.bel.userservice.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class OtpVerificationDetails {

	private GetOtp getOtp;

	private boolean mobileOtpVerified;

	private boolean emailOtpVerified;

	String token;

	String message;

	String messageCode;
}
