package org.bel.userservice.repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.bel.userservice.entity.Role;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface RoleRepo extends JpaRepository<Role, String> {

	@Query(value = "SELECT r.* FROM pf_role r WHERE r.id IN (SELECT u2r.role_id FROM pf_user2role_map u2r WHERE u2r.user_uuid = :userUuid)", nativeQuery = true)
	List<Role> getRolesByUuid(@Param("userUuid") UUID userUuid);

	Role findByName(String name);

	@Query(value = "SELECT r.* FROM pf_role r " +
			"JOIN pf_user2role_map u2r ON r.id = u2r.role_id " +
			"JOIN pf_tenant2role_map o2r ON r.id = o2r.pf_role_id " +
			"WHERE u2r.user_uuid = :userUuid AND o2r.pf_tenant_id = :tenantId", nativeQuery = true)
	List<Role> getRolesByUserAndTenant(@Param("userUuid") UUID userUuid, @Param("tenantId") String tenantId);

	@Query("SELECT r FROM Role r WHERE r.parentRole = :parentRole")
	List<Role> findRolesByParentRole(@Param("parentRole") Role parentRole);

	@Query(value = "SELECT r.id FROM pf_role r WHERE r.parentrole = (SELECT t2r.pf_role_id FROM pf_tenant2role_map t2r WHERE t2r.pf_tenant_id = :tenantId) AND r.name = UPPER(:name)", nativeQuery = true)
	String getRoleIdByTenantId(@Param("name") String roleName, @Param("tenantId") String tenantId);

	@Query(value= " SELECT id FROM pf_role WHERE id ILIKE ANY (ARRAY['%.ADMIN', '%.SUPERVISOR', '%.ENUMERATOR'])", nativeQuery = true)
	List<String> getAllValidRoles(@Param("userUuid") UUID userUuid);
}
