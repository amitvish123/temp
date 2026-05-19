package org.bel.census.employee.dto;

import jakarta.validation.Valid;
import lombok.Data;
import lombok.ToString;

@Data
@ToString
public class SearchDto {
	@Valid
	private RequestInfo requestInfo;
	
	private RegistrationInputDto2 searchDto;
}
