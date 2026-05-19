package com.bel.minio.dto;

import java.util.List;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class AuthResponseDto {
    private AuthUserDto userDetails;
    private String selectedTenantId;
    private List<String> selectedRoleIds;
}
