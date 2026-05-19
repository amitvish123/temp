package org.bel.mdms.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ModuleDto {
	
	private String id;
	
//	@NotBlank(message = "Module Code must not be empty.")
	private String code;

	@NotBlank(message = "Module Description must not be empty.")
	private String desc;

	@Builder.Default
	private boolean enable = true;
}