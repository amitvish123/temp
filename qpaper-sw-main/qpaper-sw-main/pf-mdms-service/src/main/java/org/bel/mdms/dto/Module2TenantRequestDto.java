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
public class Module2TenantRequestDto {
	@Valid
	private RequestInfo requestInfo;
	@Valid
	private Module2TenantMapDto moduleTenantDto;
}
