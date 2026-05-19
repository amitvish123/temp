package org.bel.mdms.dto;

import java.util.List;

import org.bel.mdms.entity.User;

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
//	@JsonProperty("selectedOrg")
//	private Tenant selectedOrg;
//	@JsonProperty("selectedRoleDetails")
//	private List<Role> selectedRoleDetails;
	@JsonProperty("selectedTenantId")
	private String selectedTenantId;
	@JsonProperty("selectedRoleIds")
	private List<String> selectedRoleIds;
}
