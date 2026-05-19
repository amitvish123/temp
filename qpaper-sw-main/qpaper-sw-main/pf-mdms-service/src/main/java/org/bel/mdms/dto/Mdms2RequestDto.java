package org.bel.mdms.dto;

import jakarta.validation.Valid;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.bel.mdms.entity.Mdms2;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Mdms2RequestDto {
	@Valid
	private RequestInfo requestInfo;
	@Valid
	private Mdms2Dto mdms2Dto;
}
