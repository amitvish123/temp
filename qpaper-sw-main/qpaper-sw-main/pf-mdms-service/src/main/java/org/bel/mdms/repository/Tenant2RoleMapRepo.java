package org.bel.mdms.repository;

import java.util.UUID;

import org.bel.mdms.entity.Tenant2RoleMap;
import org.bel.mdms.entity.Tenant;
import org.bel.mdms.entity.Role;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface Tenant2RoleMapRepo extends JpaRepository<Tenant2RoleMap, UUID>{

	@Query(value = "SELECT r.* FROM pf_tenant2role_map r WHERE r.pf_tenant_id = :tenantId AND r.pf_role_id = :roleId", nativeQuery = true)
	Tenant2RoleMap getByRolePath(@Param("tenantId") String tenantId, @Param("roleId") String roleId);
	
	boolean existsByTenantAndRole(Tenant tenant, Role role);
}
