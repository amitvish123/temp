package org.bel.mdms.dto;

import jakarta.validation.Valid;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ResourceAccessRequestDto {
	@Valid
	private RequestInfo requestInfo;
	@Valid
	private ResourceAccessDto resourceAccessDto;
}
