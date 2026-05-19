package org.bel.census.employee.dto;

import java.util.List;

import org.bel.census.employee.entity.UserV1;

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
	private UserV1 userDetails;
	@JsonProperty("selectedTenantId")
	private String selectedTenantId;
	@JsonProperty("selectedRoleIds")
	private List<String> selectedRoleIds;
}
