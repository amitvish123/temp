package org.bel.census.employee.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Embeddable
public class AuditDetails {

	@Column(name = "createdby")
	private String createdBy;

	@Column(name = "lastmodifiedby")
	private String lastModifiedBy;

	@Column(name = "createdtime")
	private Long createdTime;

	@Column(name = "lastmodifiedtime")
	private Long lastModifiedTime;
}