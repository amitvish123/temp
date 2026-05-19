package org.bel.census.employee.dto;


import java.util.List;

import jakarta.validation.Valid;
import lombok.Data;
import lombok.ToString;

@Data
@ToString
public class RegistrationRequestDto {
	@Valid
	private RequestInfo requestInfo;

	private List<RegistrationInputDto2> registrationDto;
}
