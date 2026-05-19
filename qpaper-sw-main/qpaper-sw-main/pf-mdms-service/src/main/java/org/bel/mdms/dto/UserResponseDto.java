package org.bel.mdms.dto;

import java.util.List;
import java.util.UUID;

import org.bel.mdms.entity.Tenant;
import org.bel.mdms.entity.Role;

import com.fasterxml.jackson.databind.JsonNode;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class UserResponseDto {
    private String token;
    private JsonNode userDetails;

//    private UUID selectedOrgUuid;
    private Tenant selectedTenant;

    private List<Role> selectedRoleDetails;
    private List<Tenant> selectedTenantDetails;
}