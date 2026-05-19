package org.bel.mdms.dto;

import lombok.*;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DepartmentRequestDto {
	private RequestInfo requestInfo;
	
	private DepartmentDto departmentDto;
}
