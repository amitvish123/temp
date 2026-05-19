package com.examcontest.qpc.dto.gatewayDto;


import java.util.List;

import com.fasterxml.jackson.annotation.JsonProperty;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class UserInfo {
    @JsonProperty("userDetails")
    private User userDetails;
    @JsonProperty("selectedTenantId")
    private String selectedTenantId;
    @JsonProperty("selectedRoleIds")
    private List<String> selectedRoleIds;
}
