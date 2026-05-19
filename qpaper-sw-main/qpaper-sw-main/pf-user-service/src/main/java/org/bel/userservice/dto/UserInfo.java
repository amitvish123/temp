package org.bel.userservice.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.bel.userservice.entity.User;


import java.util.List;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class UserInfo {
	@JsonProperty("userDetails")
	private User userDetails;
//	@JsonProperty("selectedTenant")
//	private Tenant selectedTenant;
//	@JsonProperty("selectedRoleDetails")
//	private List<Role> selectedRoleDetails;
	
	@JsonProperty("selectedTenantId")
	private String selectedTenantId;
	@JsonProperty("selectedRoleIds")
	private List<String> selectedRoleIds;
}
