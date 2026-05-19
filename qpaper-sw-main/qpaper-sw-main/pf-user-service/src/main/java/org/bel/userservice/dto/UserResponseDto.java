package org.bel.userservice.dto;

import com.fasterxml.jackson.databind.JsonNode;
import lombok.AllArgsConstructor;
import lombok.NoArgsConstructor;
import org.bel.userservice.entity.Tenant;

import java.util.List;

import org.bel.userservice.entity.Role;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class UserResponseDto {
    private String token;

    private JsonNode userDetails;

    private Tenant selectedTenant;

//    @JsonCreator
//    public UserResponseDto(@JsonProperty("token") String token,
//                           @JsonProperty("userDetails") JsonNode userDetails,
//                           @JsonProperty("selectedTenantUuid") UUID selectedTenantUuid) {
//        this.token = token;
//        this.userDetails = userDetails;
//        this.selectedTenantUuid = selectedTenantUuid;
//    }

    private List<Role> selectedRoleDetails;

    private List<Tenant> selectedTenantDetails;

    private String message;

    private String messageCode;
}
