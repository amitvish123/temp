package org.bel.gateway.springgateway.model;


import java.util.List;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class UserInfo {
	private String token;
	private User userDetails;
	private String selectedTenantId;
	private List<String> selectedRoleIds;
}
