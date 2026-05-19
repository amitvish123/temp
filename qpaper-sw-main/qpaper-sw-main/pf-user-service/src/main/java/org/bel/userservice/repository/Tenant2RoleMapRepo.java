package org.bel.userservice.repository;


import org.bel.userservice.entity.Tenant2RoleMap;
import org.bel.userservice.entity.Tenant;
import org.bel.userservice.entity.Role;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;
@Repository
public interface Tenant2RoleMapRepo extends JpaRepository<Tenant2RoleMap, UUID>{

	@Query("SELECT o.tenant FROM Tenant2RoleMap o WHERE o.role = :role")
	List<Tenant> findTenantByRole(@Param("role") Role role);

	@Query("SELECT o.role FROM Tenant2RoleMap o WHERE o.tenant = :tenant")
	Role findRoleByTenant(@Param("tenant") Tenant tenant);

	List<Tenant2RoleMap> findByTenantIn(List<Tenant> matchedTenants);

}
