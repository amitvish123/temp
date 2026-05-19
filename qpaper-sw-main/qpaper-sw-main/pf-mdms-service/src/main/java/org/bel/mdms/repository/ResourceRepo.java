package org.bel.mdms.repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.bel.mdms.entity.Resource;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ResourceRepo extends JpaRepository<Resource, String>, JpaSpecificationExecutor<Resource> {
//	List<Resource> findByUuidIn(List<UUID> uuids);

	@Query(value = "SELECT DISTINCT r.* FROM pf_resource r " +
			"LEFT JOIN pf_resource_access ra ON r.id = ra.pf_resource_id " +
			"LEFT JOIN pf_role role ON ra.pf_role_id = role.id " +
			"LEFT JOIN pf_user2role_map u2r ON ra.pf_role_id = u2r.role_id " +
			"WHERE " +
			"(:roleId IS NULL OR :roleId = '' OR role.id = :roleId) " +
			"AND (:roleName IS NULL OR :roleName = '' OR role.name = :roleName) " +
			"AND (CAST(:userUuid AS uuid) IS NULL OR u2r.user_uuid = CAST(:userUuid AS uuid)) " +
			"LIMIT :count OFFSET :offset",
			nativeQuery = true)
	List<Resource> getResourcesByUuids(
			@Param("roleId") String roleId,
			@Param("roleName") String role_name,
			@Param("userUuid") UUID user_uuid,
			@Param("count") Integer count,
			@Param("offset") Integer offset
			);
	
//	Resource findByCode(String code);

//	Optional<Resource> findByUuid(UUID resourceId);
}