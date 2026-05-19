package org.bel.mdms.repository;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

import org.bel.mdms.entity.ResourceAccess;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

public interface ResourceAccessRepo  extends JpaRepository<ResourceAccess, UUID>, JpaSpecificationExecutor<ResourceAccess> {

	@Query(value = "SELECT ra.* FROM pf_resource_access ra WHERE ra.pf_role_id = (SELECT r.id FROM pf_role r WHERE r.id = :roleId) AND ra.pf_resource_id = (SELECT r.id FROM pf_resource r WHERE r.id = :resourceId)", nativeQuery = true)
	ResourceAccess getByRoleIdAndResourceId(@Param("resourceId") String resourceId,
			@Param("roleId") String roleId);
	
	@Query(value = "SELECT DISTINCT ra.* FROM pf_resource_access ra " +
			"LEFT JOIN pf_role r ON ra.pf_role_id = r.id " +
			"LEFT JOIN pf_user2role_map u2r ON ra.pf_role_id = u2r.role_id " +
			"WHERE " +
			"(COALESCE(:roleId, '') = '' OR r.id = :roleId) " +
			"AND (CAST(:userUuid AS uuid) IS NULL OR u2r.user_uuid = CAST(:userUuid AS uuid)) " +
			"LIMIT :count OFFSET :offset",
			nativeQuery = true)
	List<ResourceAccess> getResourcesAccessByParams(
			@Param("roleId") String roleId,
			@Param("userUuid") UUID user_uuid,
			@Param("count") Integer count,
			@Param("offset") Integer offset
			);

	@Query("SELECT CASE WHEN COUNT(r) > 0 THEN true ELSE false END " +
       "FROM ResourceAccess r " +
       "WHERE r.resource.id = :resourceId AND r.role.id = :roleId")
	boolean existsByResourceIdAndRoleId(@Param("resourceId") String resourceId, @Param("roleId") String roleId);
	
	@Modifying
    @Transactional
    @Query("DELETE FROM ResourceAccess ra WHERE ra.resource.id IN :resourceIds")
    void deleteByResourceIds(@Param("resourceIds") Collection<String> resourceIds);
}