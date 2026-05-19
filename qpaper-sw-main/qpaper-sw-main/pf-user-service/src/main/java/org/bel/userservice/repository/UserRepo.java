package org.bel.userservice.repository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.bel.census.employee.entity.UserAllotment;
import org.bel.userservice.dto.UserDtlsProjection;
import org.bel.userservice.entity.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface UserRepo extends JpaRepository<User, UUID> {
	
	User findByUuid(UUID Uuid);
	boolean existsByUsername(String username);
	User findByUsername(String username);

	boolean existsByEmailId(String emailid);

	boolean existsByPhoneNo(String phoneNo);

	User findByEmailId(String emailId);

	User findByPhoneNo(String phoneNo);
//	List<User> findAllByIsDeletedFalse();
	
//	@Query(value = "SELECT DISTINCT u.* FROM pf_user u " +
//	        "LEFT JOIN pf_user2role_map u2r ON u.uuid = u2r.user_uuid " +
//	        "LEFT JOIN pf_user2tenant_map u2o ON u.uuid = u2o.user_uuid " +
//	        "WHERE " +
//	        "(CAST(:uuid AS uuid) IS NULL OR u.uuid = CAST(:uuid AS uuid)) AND " +
//	        "(:firstName IS NULL OR u.first_name = :firstName) AND " +
//	        "(:middleName IS NULL OR u.middle_name = :middleName) AND " +
//	        "(:lastName IS NULL OR u.last_name = :lastName) AND " +
//	        "(:phoneNo IS NULL OR regexp_replace(u.phone_no, '[^0-9]+', '', 'g') = regexp_replace(:phoneNo, '[^0-9]+', '', 'g')) AND " +
//	        "(:altPhoneNo IS NULL OR regexp_replace(u.alt_phone_no, '[^0-9]+', '', 'g') = regexp_replace(:altPhoneNo, '[^0-9]+', '', 'g')) AND " +
//	        "(:emailId IS NULL OR u.email_id = :emailId) AND " +
//	        "(:username IS NULL OR u.username = :username) AND " +
//			"(:aadhaarNumber IS NULL OR u.aadhaar_number = :aadhaarNumber) AND "+
//			"(:panNumber IS NULL OR u.pan_number = :panNumber) AND "+
//	        "(:applyRoleFilter = false OR u2r.role_id IN (:roleIds)) AND " +
//	        "(:applyTenantFilter = false OR u2o.tenant_id IN (:tenantIds)) AND " +
//	        "u.is_deleted = false " +
//	        "LIMIT :count OFFSET :offset",
//	        nativeQuery = true)
//	List<User> findByParameters(@Param("uuid") UUID uuid,
//	                            @Param("firstName") String firstName,
//	                            @Param("middleName") String middleName,
//	                            @Param("lastName") String lastName,
//	                            @Param("phoneNo") String phoneNo,
//	                            @Param("altPhoneNo") String altPhoneNo,
//	                            @Param("emailId") String emailId,
//	                            @Param("username") String username,
//	                            @Param("roleIds") List<String> roleIds,
//	                            @Param("tenantIds") List<String> tenantIds,
//	                            @Param("applyRoleFilter") boolean applyRoleFilter,
//	                            @Param("applyTenantFilter") boolean applyTenantFilter,
//	                            @Param("count") Integer count,
//	                            @Param("offset") Integer offset,
//								@Param("aadhaarNumber") String aadhaarNumber,
//								@Param("panNumber") String panNumber);


	@Query(value = "SELECT DISTINCT u.* FROM pf_user u " +
			"LEFT JOIN pf_user2role_map u2r ON u.uuid = u2r.user_uuid " +
			"LEFT JOIN pf_user2tenant_map u2o ON u.uuid = u2o.user_uuid " +
			"WHERE " +
			"(CAST(:uuid AS uuid) IS NULL OR u.uuid = CAST(:uuid AS uuid)) AND " +
			"(:firstName IS NULL OR u.first_name = :firstName) AND " +
			"(:middleName IS NULL OR u.middle_name = :middleName) AND " +
			"(:lastName IS NULL OR u.last_name = :lastName) AND " +
			"(:phoneNo IS NULL OR regexp_replace(u.phone_no, '[^0-9]+', '', 'g') = regexp_replace(:phoneNo, '[^0-9]+', '', 'g')) AND " +
			"(:altPhoneNo IS NULL OR regexp_replace(u.alt_phone_no, '[^0-9]+', '', 'g') = regexp_replace(:altPhoneNo, '[^0-9]+', '', 'g')) AND " +
			"(:emailId IS NULL OR u.email_id = :emailId) AND " +
			"(:username IS NULL OR u.username = :username) AND " +
			"(:aadhaarNumber IS NULL OR u.aadhaar_number = :aadhaarNumber) AND " +
			"(:panNumber IS NULL OR u.pan_number = :panNumber) AND " +
			"(:applyRoleFilter = false OR u2r.role_id = ANY(CAST(:roleIds AS text[]))) AND " +
			"(:applyTenantFilter = false OR u2o.tenant_id = ANY(CAST(:tenantIds AS text[]))) AND " +
			"u.is_deleted = false " +
			"LIMIT :count OFFSET :offset",
			nativeQuery = true)
	List<User> findByParameters(@Param("uuid") UUID uuid,
								@Param("firstName") String firstName,
								@Param("middleName") String middleName,
								@Param("lastName") String lastName,
								@Param("phoneNo") String phoneNo,
								@Param("altPhoneNo") String altPhoneNo,
								@Param("emailId") String emailId,
								@Param("username") String username,
								@Param("roleIds") String roleIds,        // ← String now, not List
								@Param("tenantIds") String tenantIds,    // ← String now, not List
								@Param("applyRoleFilter") boolean applyRoleFilter,
								@Param("applyTenantFilter") boolean applyTenantFilter,
								@Param("count") Integer count,
								@Param("offset") Integer offset,
								@Param("aadhaarNumber") String aadhaarNumber,
								@Param("panNumber") String panNumber);
	
	@Query("SELECT u FROM User u WHERE u.username NOT LIKE :prefix%")
	List<User> findByUsernameNotStartingWith(String prefix);

    @Query("SELECT DISTINCT u FROM User u " +
            "LEFT JOIN u.user2RoleMap u2r " +
            "WHERE (u2r.role.name = 'ENUMERATOR' " +
            "OR u2r.role.name = 'SUPERVISOR') " +
            "AND u.username NOT LIKE :prefix%")
    List<User> findUsersByHavingEnumeratorOrSupervisorRoles(String prefix);



	//ADMIN PANEL RELATED
	@Query("SELECT u FROM User u WHERE u.uuid = :uuid")
	Optional<User> findByUserUuid(@Param("uuid")UUID userUuid);

	@Query(value = "SELECT role_id FROM pf_user2role_map WHERE user_uuid = :userUuid", nativeQuery = true)
	List<String> getUserRoles(@Param("userUuid") UUID userUuid);





	//Using Pagination queries

	@Query(value = """
    SELECT 
        u.uuid AS uuid,
        u.first_name AS firstName,
        u.middle_name AS middleName,
        u.last_name AS lastName,
        u.phone_no AS phoneNo,
        u.email_id AS emailId,
        u.username AS username,
        STRING_AGG(DISTINCT urm.role_id, ',') AS role_ids,
        STRING_AGG(DISTINCT utm.tenant_id, ',') AS tenant_ids
    FROM pf_user u
    JOIN pf_user2tenant_map utm ON u.uuid = utm.user_uuid
    JOIN pf_user2role_map urm ON u.uuid = urm.user_uuid
    WHERE utm.tenant_id IN (:tenantIds)
      AND u.uuid != :userUuid
      AND (:nameFilter IS NULL OR 
           LOWER(u.first_name) LIKE LOWER(CONCAT('%', :nameFilter, '%')) OR
           LOWER(u.middle_name) LIKE LOWER(CONCAT('%', :nameFilter, '%')) OR
           LOWER(u.last_name) LIKE LOWER(CONCAT('%', :nameFilter, '%')))
      AND (:usernameFilter IS NULL OR 
           LOWER(u.username) LIKE LOWER(CONCAT('%', :usernameFilter, '%')))
      AND (:roleFilter IS NULL OR 
           LOWER(urm.role_id) LIKE LOWER(CONCAT('%', :roleFilter, '%')))
      AND u.is_deleted = false
    GROUP BY u.uuid, u.first_name, u.middle_name, u.last_name, u.phone_no, u.email_id, u.username
    ORDER BY u.username, u.uuid
""",
			countQuery = """
    SELECT COUNT(DISTINCT u.uuid)
    FROM pf_user u
    JOIN pf_user2tenant_map utm ON u.uuid = utm.user_uuid
    JOIN pf_user2role_map urm ON u.uuid = urm.user_uuid
    WHERE utm.tenant_id IN (:tenantIds)
      AND u.uuid != :userUuid
      AND (:nameFilter IS NULL OR 
           LOWER(u.first_name) LIKE LOWER(CONCAT('%', :nameFilter, '%')) OR
           LOWER(u.middle_name) LIKE LOWER(CONCAT('%', :nameFilter, '%')) OR
           LOWER(u.last_name) LIKE LOWER(CONCAT('%', :nameFilter, '%')))
      AND (:usernameFilter IS NULL OR 
           LOWER(u.username) LIKE LOWER(CONCAT('%', :usernameFilter, '%')))
      AND (:roleFilter IS NULL OR 
           LOWER(urm.role_id) LIKE LOWER(CONCAT('%', :roleFilter, '%')))
      AND u.is_deleted = false
""",
			nativeQuery = true)
	Page<UserDtlsProjection> findAllUsersByTenantExcludingSelfPaginated(
			@Param("tenantIds") List<String> tenantIds,
			@Param("userUuid") UUID userUuid,
			@Param("nameFilter") String nameFilter,
			@Param("usernameFilter") String usernameFilter,
			@Param("roleFilter") String roleFilter,
			Pageable pageable
	);

	// NEW: Paginated query for users in child tenants
	@Query(value = """
    SELECT 
        u.uuid AS uuid,
        u.first_name AS firstName,
        u.middle_name AS middleName,
        u.last_name AS lastName,
        u.phone_no AS phoneNo,
        u.email_id AS emailId,
        u.username AS username,
        STRING_AGG(DISTINCT ur.role_id, ',') AS role_ids,
        STRING_AGG(DISTINCT ut.tenant_id, ',') AS tenant_ids
    FROM pf_user u
    JOIN pf_user2role_map ur ON u.uuid = ur.user_uuid
    JOIN pf_user2tenant_map ut ON u.uuid = ut.user_uuid
    JOIN pf_tenant2tenant_map t2t ON ut.tenant_id = t2t.pf_tenant_id_child
    WHERE t2t.pf_tenant_id_parent IN (:tenantIds)
      AND (
          :nameFilter IS NULL OR 
          LOWER(u.first_name) LIKE LOWER(CONCAT('%', :nameFilter, '%')) OR
          LOWER(u.middle_name) LIKE LOWER(CONCAT('%', :nameFilter, '%')) OR
          LOWER(u.last_name) LIKE LOWER(CONCAT('%', :nameFilter, '%'))
      )
      AND (
          :usernameFilter IS NULL OR 
          LOWER(u.username) LIKE LOWER(CONCAT('%', :usernameFilter, '%'))
      )
      AND (
          :roleFilter IS NULL OR 
          LOWER(ur.role_id) LIKE LOWER(CONCAT('%', :roleFilter, '%'))
      )
      AND (
          :tenantFilter IS NULL OR
          LOWER(ut.tenant_id) LIKE LOWER(CONCAT('%', :tenantFilter, '%'))
      )
      AND u.is_deleted = false
    GROUP BY 
        u.uuid, u.first_name, u.middle_name, u.last_name,
        u.phone_no, u.email_id, u.username
    ORDER BY u.username, u.uuid
""",
			countQuery = """
    SELECT COUNT(DISTINCT u.uuid)
    FROM pf_user u
    JOIN pf_user2role_map ur ON u.uuid = ur.user_uuid
    JOIN pf_user2tenant_map ut ON u.uuid = ut.user_uuid
    JOIN pf_tenant2tenant_map t2t ON ut.tenant_id = t2t.pf_tenant_id_child
    WHERE t2t.pf_tenant_id_parent IN (:tenantIds)
      AND (
          :nameFilter IS NULL OR 
          LOWER(u.first_name) LIKE LOWER(CONCAT('%', :nameFilter, '%')) OR
          LOWER(u.middle_name) LIKE LOWER(CONCAT('%', :nameFilter, '%')) OR
          LOWER(u.last_name) LIKE LOWER(CONCAT('%', :nameFilter, '%'))
      )
      AND (
          :usernameFilter IS NULL OR 
          LOWER(u.username) LIKE LOWER(CONCAT('%', :usernameFilter, '%'))
      )
      AND (
          :roleFilter IS NULL OR 
          LOWER(ur.role_id) LIKE LOWER(CONCAT('%', :roleFilter, '%'))
      )
      AND (
          :tenantFilter IS NULL OR
          LOWER(ut.tenant_id) LIKE LOWER(CONCAT('%', :tenantFilter, '%'))
      )
      AND u.is_deleted = false
""",
			nativeQuery = true)
	Page<UserDtlsProjection> findUsersInChildTenantsOfParentPaginated(
			@Param("tenantIds") List<String> tenantIds,
			@Param("nameFilter") String nameFilter,
			@Param("usernameFilter") String usernameFilter,
			@Param("roleFilter") String roleFilter,
			@Param("tenantFilter") String tenantFilter,
			Pageable pageable
	);


}
