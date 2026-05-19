package org.bel.mdms.repository;

import java.util.List;
import java.util.UUID;

import org.bel.mdms.entity.Tenant2TenantMap;
import org.bel.mdms.entity.Tenant;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface Tenant2TenantMapRepo extends JpaRepository<Tenant2TenantMap, UUID> {

	@Query(value = "SELECT o.* FROM pf_tenant2tenant_map o WHERE o.pf_tenant_id_parent = :id", nativeQuery = true)
	List<Tenant2TenantMap> getByChildTenant(@Param("id") String id);

	@Query(value = "SELECT o.* FROM pf_tenant2tenant_map o WHERE o.pf_tenant_id_child = :tenantId AND o.pf_tenant_id_parent = :parentId", nativeQuery = true)
	Tenant2TenantMap getByTenantId(@Param("tenantId") String tenantId, @Param("parentId") String parentId);
	
	boolean existsByParentTenantAndChildTenant(Tenant parentTenant, Tenant childTenant);
}
