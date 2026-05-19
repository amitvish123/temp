package org.bel.userservice.repository;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import jakarta.transaction.Transactional;
import org.bel.userservice.entity.Tenant;
import org.bel.userservice.entity.User;
import org.bel.userservice.entity.User2TenantMap;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface User2TenantRepo extends JpaRepository<User2TenantMap, UUID> {

	@Query(value = "SELECT u.* FROM pf_user2tenant_map u WHERE u.user_uuid = :userUuid", nativeQuery = true)
	List<User2TenantMap> findByUser(@Param("userUuid") UUID userUuid);

	@Query(value = "SELECT u.* FROM pf_user2tenant_map u WHERE u.user_uuid = :uuid1 AND u.tenant_id = :uuid2", nativeQuery = true)
	User2TenantMap findByUserAndTenant(UUID uuid1, UUID uuid2);

	Optional<User2TenantMap> findByUserAndTenant(User user, Tenant tenant);

	@Query("SELECT uom.tenant FROM User2TenantMap uom WHERE uom.user = :user")
	List<Tenant> findTenantsByUser(@Param("user") User user);

	@Query(value = "SELECT tenant_id FROM pf_user2tenant_map WHERE user_uuid = :userUuid", nativeQuery = true)
	List<String> getUserTenants(@Param("userUuid") UUID userUuid);

	@Query(value = """
    SELECT CASE 
        WHEN EXISTS (
            SELECT 1 FROM pf_user2tenant_map utm
            WHERE utm.user_uuid = :targetUserUuid 
            AND utm.tenant_id IN (:requestingUserTenantIds)
        ) THEN true
        WHEN EXISTS (
            SELECT 1 FROM pf_user2tenant_map utm
            JOIN pf_tenant2tenant_map t2t ON utm.tenant_id = t2t.pf_tenant_id_child
            WHERE utm.user_uuid = :targetUserUuid 
            AND t2t.pf_tenant_id_parent IN (:requestingUserTenantIds)
        ) THEN true
        ELSE false
    END
""", nativeQuery = true)
	boolean isUserInSameTenantOrParentTenant(
			@Param("targetUserUuid") UUID targetUserUuid,
			@Param("requestingUserTenantIds") List<String> requestingUserTenantIds
	);

	@Modifying
	@Transactional
	@Query("DELETE FROM User2TenantMap u WHERE u.user.uuid = :userUuid AND u.tenant.id IN :tenantIds")
	void deleteByUserAndTenantIds(@Param("userUuid") UUID userUuid, @Param("tenantIds") Set<String> tenantIds);

	@Modifying
	@Transactional
	@Query("DELETE FROM User2TenantMap u WHERE u.user.uuid = :userUuid")
	void deleteAllByUser(@Param("userUuid") UUID userUuid);
}
