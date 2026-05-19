package org.bel.mdms.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "pf_module")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Module {
	@Id
	@Column(name = "id", unique = true)
	private String id;

	@Column(name = "description")
	private String desc;

	@Column(name = "enabled", columnDefinition = "BOOLEAN DEFAULT TRUE")
	private boolean enable;

	@Embedded
	private AuditDetails auditDetails;
}