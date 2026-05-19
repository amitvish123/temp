package org.bel.mdms.dto;

import java.util.UUID;

import lombok.Data;

@Data
public class Tenant2TenantResponseDto {
	private UUID uuid;
    private SimpleTenantResponseDto childTenant;
}
