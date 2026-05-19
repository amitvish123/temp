package org.bel.userservice.dto;

import jakarta.validation.Valid;
import lombok.Data;

@Data
public class RequestInfoDto {

	@Valid
	private RequestInfo requestInfo;
	
	@Valid
	private RegistrationInputDto userDto;
}
