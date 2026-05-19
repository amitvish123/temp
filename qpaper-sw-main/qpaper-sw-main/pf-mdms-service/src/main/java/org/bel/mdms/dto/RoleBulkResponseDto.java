package org.bel.mdms.dto;

import java.util.Collections;
import java.util.List;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class RoleBulkResponseDto {
	private int totalRolesSentForCreation;
    private int totalRolesNotCreated;
    private int totalRolesCreated;
    private List<RoleResponseDto> rolesCreated;
    private List<String> errorDescList;

    public static RoleBulkResponseDto empty() {
        return RoleBulkResponseDto.builder()
                .totalRolesSentForCreation(0)
                .totalRolesCreated(0)
                .totalRolesNotCreated(0)
                .rolesCreated(Collections.emptyList())
                .errorDescList(Collections.emptyList())
                .build();
    }
}
