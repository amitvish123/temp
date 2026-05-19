package org.bel.mdms.entity;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonManagedReference;

import jakarta.persistence.Column;
import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "pf_tenant")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Tenant {

	@Id
//	@GeneratedValue (strategy = GenerationType.AUTO)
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

	@JsonManagedReference
	@OneToMany(mappedBy = "tenant", fetch = FetchType.LAZY)
	@JsonIgnoreProperties({"hibernateLazyInitializer", "handler"})
	private List<Tenant2RoleMap> tenant2RoleMap;

	@JsonManagedReference
	@OneToMany(mappedBy = "parentTenant", fetch = FetchType.LAZY)
	@JsonIgnoreProperties({"hibernateLazyInitializer", "handler"})
	private List<Tenant2TenantMap> tenant2TenantMap;

	@Override
    public String toString() {
        return "Tenant{" +
                "id=" + id +
                ", name='" + name + '\'' +
                ", description='" + description + '\'' +
                ", code='" + code + '\'' +
//                ", path='" + path + '\'' +
                '}';
    }
	////	@JsonManagedReference
	//	@OneToMany(mappedBy = "childOrg")
	//	private List<Tenant2TenantMap> childOrgMaps;
}