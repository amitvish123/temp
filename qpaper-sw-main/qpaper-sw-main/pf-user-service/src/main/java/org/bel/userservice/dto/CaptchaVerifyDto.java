package org.bel.userservice.dto;

import jakarta.validation.Valid;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class CaptchaVerifyDto {
	
	@Valid
	private RequestInfo requestInfo;
	private String captchaToken;
	private String captchaInput;
}
