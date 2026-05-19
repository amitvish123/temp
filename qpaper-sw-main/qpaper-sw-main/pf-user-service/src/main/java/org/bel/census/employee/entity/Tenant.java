
package org.bel.census.employee.entity;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.bel.userservice.entity.AuditDetails;

@Entity(name = "TenantEmployeeService")
@Table(name = "pf_tenant")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
@JsonIgnoreProperties(ignoreUnknown = true)
public class Tenant {

	@Id
//	@GeneratedValue (strategy = GenerationType.UUID)
	@Column(name = "id")
	private String id;
	@Column(name = "name")
	private String name;
	@Column(name = "description")
	private String description;
	@Column(name="code")
	private String code;

//	@Column(name="path")
//	private String path;

	@Embedded
	private AuditDetails auditDetails;
}