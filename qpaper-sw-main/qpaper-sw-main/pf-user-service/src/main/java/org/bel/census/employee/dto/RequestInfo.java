package org.bel.census.employee.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class RequestInfo {
	@JsonProperty("authToken")
	@NotBlank(message = "AuthToken must not be empty")
	private String authToken;
	@JsonProperty("userInfo")
	private UserInfo userInfo;
}
