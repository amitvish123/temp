package org.bel.mdms.dto;

import java.util.Collections;
import java.util.List;

import org.bel.mdms.entity.Tenant;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class TenantsResponseDto {
	private int totalTenantsSentForCreation;
    private int totalTenantsNotCreated;
    private int totalTenantsCreated;
    private List<Tenant> tenantsCreated;
    private List<String> errorDescList;

    public static TenantsResponseDto empty() {
        return TenantsResponseDto.builder()
                .totalTenantsSentForCreation(0)
                .totalTenantsCreated(0)
                .totalTenantsNotCreated(0)
                .tenantsCreated(Collections.emptyList())
                .errorDescList(Collections.emptyList())
                .build();
    }
}
