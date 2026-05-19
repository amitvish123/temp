package org.bel.mdms.dto;

import java.util.Collections;
import java.util.List;

import org.bel.mdms.entity.Department;

import lombok.*;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class DeptBulkResponseDto {
	private int totalDepartmentsSentForCreation;
    private int totalDepartmentsNotCreated;
    private int totalDepartmentsCreated;
    private List<Department> departmentsCreated;
    private List<String> errorDescList;

    public static DeptBulkResponseDto empty() {
        return DeptBulkResponseDto.builder()
                .totalDepartmentsSentForCreation(0)
                .totalDepartmentsCreated(0)
                .totalDepartmentsNotCreated(0)
                .departmentsCreated(Collections.emptyList())
                .errorDescList(Collections.emptyList())
                .build();
    }
}
