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

@Data
@Entity
@Table(name = "pf_resource_access")
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ResourceAccess {

	@Id
	@GeneratedValue (strategy = GenerationType.AUTO)
	@Column(name = "uuid")
	private UUID uuid;

	@ManyToOne
	@JoinColumn(name = "pf_resource_id")
	private Resource resource;

	@ManyToOne
	@JoinColumn(name = "pf_role_id")
	private Role role;

	@Embedded
	private AuditDetails auditDetails;

}