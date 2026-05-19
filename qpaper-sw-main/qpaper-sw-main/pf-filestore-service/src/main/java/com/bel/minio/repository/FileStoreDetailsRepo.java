package com.bel.minio.repository;

import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.bel.minio.entity.FileStoreDetails;

public interface FileStoreDetailsRepo extends JpaRepository<FileStoreDetails, UUID> {


	@Query(value = "SELECT o.pf_role_id FROM pf_tenant2role_map o WHERE o.pf_tenant_id = :tenantId", nativeQuery = true)
	String findTenantRoleIdUsingTenantId(@Param("tenantId") String tenantId);
	
	@Query(value = "SELECT m.uuid FROM pf_module m WHERE m.code = :moduleCode", nativeQuery = true)
	UUID findUuidOfModuleCode(@Param("moduleCode") String moduleCode);
	
	@Query("SELECT fsd FROM FileStoreDetails fsd " +
		       "LEFT JOIN FETCH fsd.fileStoreAccessTenantRoleList fsao " +
		       "LEFT JOIN FETCH fsd.fileStoreAcessUserInstList fsauil " +
		       "LEFT JOIN FETCH fsd.fileStoreAccessTenantUserRoleList fsaoiur " +
		       "WHERE fsd.uuid = :filestoreId")
		FileStoreDetails findByFilestoreId(@Param("filestoreId") UUID filestoreId);

	@Query("SELECT f.filePath FROM FileStoreDetails f WHERE f.uuid = :uuid")
	String findFilePathByUuid(@Param("uuid") UUID uuid);
	
	@Query(value = "SELECT CASE WHEN COUNT(*) > 0 THEN true ELSE false END FROM pf_role r WHERE r.id = :roleId", nativeQuery = true)
	boolean existsByRoleId(@Param("roleId") String roleId);
	
	@Query(value = "SELECT CASE WHEN COUNT(*) > 0 THEN true ELSE false END FROM pf_tenant o WHERE o.id = :tenantId", nativeQuery = true)
	boolean existsByTenantId(@Param("tenantId") String tenantId);

	@Query(value = "SELECT CASE WHEN COUNT(*) > 0 THEN true ELSE false END FROM pf_tenant2role_map o WHERE o.pf_tenant_id = :tenantId "
			+ "AND o.pf_role_id IN (SELECT r.parentrole FROM pf_role r WHERE r.id = :roleId)", nativeQuery = true)
	boolean existsByTenantRoleMap(@Param("roleId") String roleId, @Param("tenantId") String tenantId);
	
	@Query(value = "SELECT CASE WHEN COUNT(*) > 0 THEN true ELSE false END FROM pf_user u WHERE u.uuid = :userId", nativeQuery = true)
	boolean existsByUserId(@Param("userId") UUID uuid);
	
	@Query(value = "SELECT CASE WHEN COUNT(*) > 0 THEN true ELSE false END FROM pf_role r WHERE r.id = :tenantRoleId AND r.type = 'TENANT'", nativeQuery = true)
	boolean existsByTenantRoleId(@Param("tenantRoleId") String tenantRoleId);

	@Query("SELECT DISTINCT fsd FROM FileStoreDetails fsd " +
			"LEFT JOIN FETCH fsd.fileStoreAccessTenantUserRoleList " +
			"WHERE LOWER(fsd.bucketName) = LOWER(:bucketName)")
	List<FileStoreDetails> findByBucketNameWithTenantUserRoles(@Param("bucketName") String bucketName);

	@Query(value = """
    SELECT COALESCE(SUM(file_count), 0)
    FROM pf_filestore_dtls
    WHERE user_id_master_qn_code = :userIdMasterQnCode
""", nativeQuery = true)
	Integer getTotalFileCountByUserIdMasterQnCode(
			@Param("userIdMasterQnCode") String userIdMasterQnCode
	);

    List<FileStoreDetails> findAllByUserIdMasterQnCode(String userIdMasterQnCode);
}
