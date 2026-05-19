package com.bel.minio.entity;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

import com.fasterxml.jackson.annotation.JsonManagedReference;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "pf_filestore_dtls")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class FileStoreDetails {
	@Id
	@Column(name = "uuid")
//	@GeneratedValue(strategy = GenerationType.AUTO)
	private UUID uuid;

	@Column(name = "filename")
	private String filename;

	@Column(name = "tenantid")
	private String tenantId;
	
	@Column(name = "moduleid")
	private String moduleId;

	@Column(name = "accesstype")
	private String accessType;

	@Column(name = "reason")
	private String reason;
	
	@Column(name = "applicationno")
	private String applicationNo;

	@Column(name = "bucketname")
	private String bucketName;
	
	@Column(name = "filepath")
	private String filePath;

	@Column(name = "user_id_master_qn_code")
	private String userIdMasterQnCode;

	@Column(name = "file_count")
	private Integer fileCount;

	@Embedded
	private AuditDetails auditDetails;

    @JsonManagedReference
    @OneToMany(mappedBy = "filestoreId", cascade = CascadeType.ALL)  
    private Set<FileStoreAccessTenantRole> fileStoreAccessTenantRoleList = new HashSet<>();

    @JsonManagedReference
    @OneToMany(mappedBy = "filestoreId", cascade = CascadeType.ALL) 
    private Set<FileStoreAccessUserInst> fileStoreAcessUserInstList = new HashSet<>();

    @JsonManagedReference
    @OneToMany(mappedBy = "filestoreId", cascade = CascadeType.ALL)   
    private Set<FileStoreAccessTenantUserRole> fileStoreAccessTenantUserRoleList = new HashSet<>();
}
