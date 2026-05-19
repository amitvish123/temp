package org.bel.gateway.springgateway.model;

import java.util.UUID;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ResourceAccess {

	private UUID uuid;

	private Resource resource;

	private Role role;


}