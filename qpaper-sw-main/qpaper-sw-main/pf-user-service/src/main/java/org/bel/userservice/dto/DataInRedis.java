package org.bel.userservice.dto;

import java.util.List;

import lombok.*;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class DataInRedis {
	private String token;
	private AuthUserDto userDetails;
	private String selectedTenantId;
	private List<String> selectedRoleIds;
}
