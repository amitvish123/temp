package org.bel.mdms.entity;

import com.fasterxml.jackson.annotation.JsonInclude;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "pf_department")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public class Department {
	@Id
	@Column(name = "id")
	private String id;
	
	@Column(name = "description", length = 100, nullable = false)
	private String description;
	
	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "parent_tenant_role")
	private Role parent_tenant_role;

	@Embedded
	private AuditDetails auditDetails;
}
