package com.examcontest.qpc.repository;

import com.examcontest.qpc.dto.gatewayDto.User;
import com.examcontest.qpc.dto.response.RoleResponseDto;
import com.examcontest.qpc.entity.AdminDecision;
import jakarta.transaction.Transactional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface AdminDecisionRepository extends JpaRepository<AdminDecision, Long> {
    Optional<AdminDecision> findByMasterQnId(Long masterQnId);

    @Query(value = """
    SELECT DISTINCT
           mq.exam_name,
           mq.exam_year,
           s.id AS subject_id,
           s.name AS subject_name
    FROM master_questions mq
    JOIN subjects s ON mq.subject_id = s.id
    """, nativeQuery = true)
    List<Object[]> findExamYearAndSubjectFlat();

    @Query(value = """
    SELECT u.uuid,
           u.first_name,
           u.last_name,
           u.email_id,
           u.username,
           utm.tenant_id,
           urm.role_id
    FROM pf_user u
    JOIN pf_user2role_map urm ON u.uuid = urm.user_uuid
    LEFT JOIN pf_user2tenant_map utm ON u.uuid = utm.user_uuid
    WHERE LOWER(urm.role_id) = LOWER(:roleName)
    """, nativeQuery = true)
    List<Object[]> findUsersByRoleNative(@Param("roleName") String roleName);

    @Modifying
    @Transactional
    @Query(value = "DELETE FROM pf_user2role_map WHERE user_uuid = :userUuid", nativeQuery = true)
    void deleteRoleByUserUuid(@Param("userUuid") UUID userUuid);


    @Query(value = "SELECT u.* FROM pf_user as u WHERE u.uuid = :userUuid",nativeQuery = true)
    User findByUserUuid(UUID userUuid);


//    @Query(value = """
//        SELECT CASE
//                 WHEN COUNT(*) > 0 THEN true
//                 ELSE false
//               END
//        FROM pf_role
//        WHERE id = :roleId
//        """, nativeQuery = true)
//    boolean existsRoleById(@Param("roleId") String roleId);

    @Query(value = "SELECT EXISTS (SELECT 1 FROM pf_role as r WHERE r.id = :roleId)", nativeQuery = true)
    boolean existsRoleById(@Param("roleId") String roleId);


    @Modifying
    @Transactional
    @Query(value = """
        INSERT INTO pf_user2role_map (uuid, user_uuid, role_id)
        VALUES (gen_random_uuid(), :userUuid, :roleId)
        """, nativeQuery = true)
    void updateUserRole(@Param("userUuid") UUID userUuid,
                        @Param("roleId") String roleId);

    @Query(value = """
    SELECT 
        r.id,
        r.name,
        r.description,
        r.type,
        r.parentrole
    FROM pf_role r
    """, nativeQuery = true)
    List<Object[]> getUserRoles();


    void deleteAllByMasterQnId(Long masterQnId);
}