package org.bel.mdms.entity;

import java.util.UUID;

import com.fasterxml.jackson.annotation.JsonBackReference;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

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
public class Tenant2TenantMap {

	@Id
	@GeneratedValue(strategy = GenerationType.AUTO)
	private UUID uuid;

	@JsonBackReference
	@ManyToOne
	@JoinColumn(name = "pf_tenant_id_parent")
	private Tenant parentTenant;

	//	@JsonBackReference
	@ManyToOne
	@JoinColumn(name = "pf_tenant_id_child")
	@JsonIgnoreProperties({"tenant2RoleMap", "tenant2TenantMap"})
	private Tenant childTenant;

}