package org.bel.userservice.entity;

import java.util.UUID;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "pf_tenant2tenant_map")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@JsonIgnoreProperties(ignoreUnknown = true)
@JsonInclude(JsonInclude.Include.NON_NULL)
public class Tenant2TenantMap {

	@Id
	@GeneratedValue(strategy = GenerationType.UUID)
	private UUID uuid;

	@ManyToOne
	@JoinColumn(name = "pf_tenant_id_parent")
	private Tenant parentTenant;

	@ManyToOne
	@JoinColumn(name = "pf_tenant_id_child")
	private Tenant childTenant;
	
}