package org.bel.userservice.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class PwdResetResponseDto {
	private String token;
	private String message;
	private String messageCode;
	private boolean adminResetPassword;
}
