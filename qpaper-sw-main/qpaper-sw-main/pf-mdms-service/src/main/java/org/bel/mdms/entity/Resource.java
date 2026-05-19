package org.bel.mdms.entity;

import java.util.UUID;

import org.hibernate.annotations.GenericGenerator;

import jakarta.persistence.Column;
import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Data;

@Data
@Entity
@Table(name = "pf_resource")
public class Resource {

	
//	@GeneratedValue(generator = "UUID")
//	@GenericGenerator(name = "UUID", strategy = "org.hibernate.id.UUIDGenerator")
//	@Column(name = "uuid", updatable = false, nullable = false, unique = true)
//	private UUID uuid;
	
	@Id
	@Column(name = "id")
	private String id;
	
	@Column(name = "displayname")
	private String displayName;
	
	@Column(name = "altname")
	private String altName;
	
	@Column(name = "type")
	private String type;
	
	@Column(name = "path")
	private String path;
	
	@Column(name = "orderno")
	private String orderNo;
	
	@Column(name = "icon")
	private String icon;
	
	@Column(name = "enabled")
	private boolean enabled;

	@Column(name = "link")
	private String link;
	
	@Column(name = "apiendpoint")
	private String apiEndpoint;

	@Embedded
	private AuditDetails auditDetails;

}
