package org.bel.census.employee.entity;

import java.util.UUID;

import com.fasterxml.jackson.annotation.JsonBackReference;
import com.fasterxml.jackson.annotation.JsonInclude;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public class Role {

	@Id
	@GeneratedValue (strategy = GenerationType.AUTO)
	@Column(name = "uuid")
	private UUID uuid;
	
	@Column(name = "name", nullable = false)
	private String name;
	
	@Column(name = "description", length = 100, nullable = false)
	private String description;
	
	@Column(name = "path")
	private String path;
	
	@Column(name = "type", nullable = false)
	private String type;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "parentrole")
	@JsonBackReference
	//@JsonIgnore
	private Role parentRole;

	@Embedded
	private AuditDetails auditDetails;

}