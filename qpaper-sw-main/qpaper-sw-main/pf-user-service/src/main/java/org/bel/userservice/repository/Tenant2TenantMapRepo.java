package org.bel.userservice.repository;

import org.bel.userservice.entity.Tenant2RoleMap;
import org.bel.userservice.entity.Tenant2TenantMap;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface Tenant2TenantMapRepo extends JpaRepository<Tenant2TenantMap, UUID> {

    @Query(value = """
            SELECT DISTINCT id
            FROM pf_tenant
            WHERE id IN (:adminTenants)
               OR id IN (
                   SELECT pf_tenant_id_child
                   FROM pf_tenant2tenant_map
                   WHERE pf_tenant_id_parent IN (:adminTenants)
               )
            """,
            nativeQuery = true)
    List<String> findAssignableTenantsForAdmin(
            @Param("adminTenants") List<String> adminTenants);
}
