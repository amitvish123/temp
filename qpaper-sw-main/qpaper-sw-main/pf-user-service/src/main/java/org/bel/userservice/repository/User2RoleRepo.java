package org.bel.userservice.repository;

import java.util.List;
import java.util.Set;
import java.util.UUID;

import jakarta.transaction.Transactional;
import org.bel.userservice.entity.User;
import org.bel.userservice.entity.User2RoleMap;
import org.bel.userservice.entity.User2TenantMap;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface User2RoleRepo extends JpaRepository<User2RoleMap, UUID> {

    @Query(value = "SELECT u.* FROM pf_user2role_map u WHERE u.user_uuid = :userUuid", nativeQuery = true)
    List<User2RoleMap> findByUser(@Param("userUuid") UUID userUuid);

    @Query(value = "SELECT role_id FROM pf_user2role_map WHERE user_uuid = :userUuid", nativeQuery = true)
    List<String> getUserRoles(@Param("userUuid") UUID userUuid);

    @Modifying
    @Transactional
    @Query("DELETE FROM User2RoleMap u WHERE u.user.uuid = :userUuid AND u.role.id IN :roleIds")
    void deleteByUserAndRoleIds(@Param("userUuid") UUID userUuid, @Param("roleIds") Set<String> roleIds);

    @Modifying
    @Transactional
    @Query("DELETE FROM User2RoleMap u WHERE u.user.uuid = :userUuid")
    void deleteAllByUser(@Param("userUuid") UUID userUuid);
}