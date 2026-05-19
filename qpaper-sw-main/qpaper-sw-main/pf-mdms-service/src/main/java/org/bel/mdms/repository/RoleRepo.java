package org.bel.mdms.repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.bel.mdms.entity.Role;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface RoleRepo extends JpaRepository<Role, String> {
	
//	Role findByUuid(UUID uuid);
//	Role findByName(String name);

	boolean existsByName(String name);
	
	@Query(value = "SELECT r.* FROM pf_role r WHERE r.name = :roleName AND r.parentrole = (SELECT r.id FROM pf_role r WHERE r.id = :parentRoleId)", nativeQuery = true)
	Role getByRoleNameAndParentRole(@Param("roleName") String name, @Param("parentRoleId") String parentRoleId);

	@Query(value = "SELECT DISTINCT r.* FROM pf_role r " +
			"LEFT JOIN pf_tenant2role_map o2r ON o2r.pf_role_id = r.id "
			+ "LEFT JOIN pf_user2role_map u2r ON u2r.role_id = r.id "
			+ "LEFT JOIN pf_user u ON u.uuid = u2r.user_uuid " +
			"WHERE " +
			"    (COALESCE(:roleId, '') = '' OR r.id = :roleId) " +
			"    AND (COALESCE(:name, '') = '' OR r.name = :name) " +
			"    AND (COALESCE(:path, '') = '' OR r.id = :path) " +
			"    AND (COALESCE(:type, '') = '' OR r.type = :type) " +
			"    AND (COALESCE(:tenantId, '') = '' OR o2r.pf_tenant_id = :tenantId) " +
			"	 AND (COALESCE(:emailId, '') = '' OR u.email_id = :emailId) " +
			"    LIMIT :count OFFSET :offset",
			nativeQuery = true)
	List<Role> getRolesByParam(@Param("roleId") String roleId,
			@Param("name") String name,
			@Param("path") String path,
			@Param("type") String type,
			@Param("tenantId") String tenantId,
			@Param("emailId") String emailId,
			@Param("count") Integer count,
			@Param("offset") Integer offset);
	
//	Optional<Role> findByPath(String trimmedPath);
	
	@Query(value = "SELECT r.name FROM pf_role r WHERE r.parentrole IN (SELECT o2r.pf_role_id FROM pf_tenant2role_map o2r WHERE o2r.pf_tenant_id = :id)", nativeQuery = true)
	List<String> getRoleNamesByTenantId(String id);


	//Retrieves only user roles that haven't been assigned to a resource
	@Query(value = """
			SELECT r.id
			FROM pf_role r
			LEFT JOIN pf_resource_access ra
			    ON r.id = ra.pf_role_id
			    AND ra.pf_resource_id = :resourceId
			WHERE ra.pf_role_id IS NULL
			AND r.type = 'USER';
			""", nativeQuery = true)
	List<String> getUnassignedRolesForResource(@Param("resourceId") String resourceId);
}