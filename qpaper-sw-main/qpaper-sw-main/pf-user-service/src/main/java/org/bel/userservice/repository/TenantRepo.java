package org.bel.userservice.repository;

import java.util.List;
import java.util.UUID;

import org.bel.userservice.entity.Tenant;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface TenantRepo extends JpaRepository<Tenant, String> {
    
    @Query(value = "SELECT o.* FROM pf_tenant o WHERE o.id IN (SELECT uo.tenant_id FROM pf_user2tenant_map uo WHERE uo.user_uuid = :userUuid)", nativeQuery = true)
	List<Tenant> getTenantsByUuid(@Param("userUuid") UUID userUuid);

    Tenant findByName(String name);

    @Query("SELECT o FROM Tenant o WHERE o.id NOT IN (SELECT DISTINCT orm.tenant.id FROM Tenant2RoleMap orm)")
    List<Tenant> findTenantsWithoutRoles();

}
