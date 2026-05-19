package org.bel.mdms.dto;

import jakarta.validation.Valid;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TenantRequestDtoV1 {
	@Valid
	private RequestInfo requestInfo;
	@Valid
	private List<TenantDto> tenantDto;
}
