package org.bel.mdms.repository;

import java.util.List;
import java.util.UUID;

import org.bel.mdms.entity.Module2TenantMap;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface Module2TenantMapRepo extends JpaRepository<Module2TenantMap, UUID>{

	boolean existsByModuleIdAndTenantId(String moduleId, String tenantId);
	
	@Query(value = "SELECT DISTINCT m2o.* " +
			"FROM pf_module2tenant_map m2o " +
			"LEFT JOIN pf_module m ON m2o.pf_module_id = m.id " +
			"LEFT JOIN pf_tenant o ON m2o.pf_tenant_id = o.id " +
			"WHERE " +
			"(CAST(:uuid AS uuid) IS NULL OR m2o.uuid = CAST(:uuid AS uuid)) " +
			"AND (COALESCE(:moduleId, '') = '' OR m.id = :moduleId) " +
			"AND (COALESCE(:tenantName, '') = '' OR o.name = :tenantName) " +
			"AND (COALESCE(:tenantId, '') = '' OR o.id = :tenantId) " +
			"LIMIT :count OFFSET :offset",
			nativeQuery = true)
	List<Module2TenantMap> searchModuleTenantByParams(
			@Param("uuid") UUID uuid,
			@Param("moduleId") String moduleId,
			@Param("tenantName") String tenantName,
			@Param("tenantId") String tenantId,
			@Param("count") Integer count,
			@Param("offset") Integer offset
			);
}
