package org.bel.mdms.entity;

import java.util.UUID;
import jakarta.persistence.Column;
import jakarta.persistence.Embedded;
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
@Table(name = "pf_module2tenant_map")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Module2TenantMap {

	@Id
	@GeneratedValue(strategy = GenerationType.AUTO)
	private UUID uuid;

	@ManyToOne
	@JoinColumn(name = "pf_module_id")
	private Module module;

	@ManyToOne
	@JoinColumn(name = "pf_tenant_id")
	private Tenant tenant;

	@Column(name = "enabled")
	private boolean enable;

	@Embedded
	private AuditDetails auditDetails;

}