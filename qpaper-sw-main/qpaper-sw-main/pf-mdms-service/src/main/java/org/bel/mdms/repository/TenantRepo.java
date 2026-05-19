package org.bel.mdms.repository;

import java.util.List;
import java.util.Optional;

import org.bel.mdms.dto.SimpleTenantInterface;
import org.bel.mdms.entity.Tenant;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface TenantRepo extends JpaRepository<Tenant, String> {
	Tenant findByName(String name);
	Optional<Tenant> findById(String id);
	Tenant findByCode(String code);

	@Query(value = "SELECT DISTINCT(o.*) FROM pf_tenant o "
			+ "LEFT JOIN pf_tenant2role_map o2r ON o.id = o2r.pf_tenant_id "
			+ "LEFT JOIN pf_role r ON o2r.pf_role_id = r.id "
			+ "WHERE (:id IS NULL OR o.id = :id) "
			+ "AND (:name IS NULL OR o.name = :name) "
			+ "AND (COALESCE(:roleIds, '{}') = '{}' OR r.id IN (:roleIds)) "
			+ "LIMIT :count OFFSET :offset", nativeQuery = true)
	List<Tenant> searchTenants(
			@Param("id") String id,
			@Param("name") String name,
			@Param("roleIds") List<String> roleIds,
			@Param("count") Integer count,
			@Param("offset") Integer offset);

	@Query(value = "SELECT o.* FROM pf_tenant o LEFT JOIN pf_tenant2role_map o2r ON o2r.pf_tenant_id = o.id "
			+ "WHERE o2r.pf_role_id = (SELECT r.id FROM pf_role r WHERE r.id = :id)", nativeQuery = true)
	List<Tenant> findByParentRole(String id);
	
	@Query("SELECT o FROM Tenant o WHERE o.description NOT LIKE :string")
	List<Tenant> findByDescriptionNotHaving(String string);
	
//	Tenant findByPath(String path);

	@Query(value = """
		SELECT child.id AS id,
			child.name AS name,
			child.description AS description,
			child.code AS code
		FROM pf_tenant2tenant_map map
		JOIN pf_tenant child ON child.id = map.pf_tenant_id_child
		WHERE map.pf_tenant_id_parent = :parentTenantId
	""", nativeQuery = true)
	List<SimpleTenantInterface> findChildrenTenantsByParentTenantId(@Param("parentTenantId") String parentTenantId);

	@Query(value = """
	SELECT id, name, description, code, similarity(name, :searchQuery) AS score
	FROM pf_tenant
	WHERE name % :searchQuery
	ORDER BY score DESC
	LIMIT 10
	""",nativeQuery = true)
	List<SimpleTenantInterface> findSuggestions(@Param(("searchQuery")) String searchQuery);

	@Query(value = """
    WITH RECURSIVE tenant_path AS (
        SELECT
            pf_tenant_id_parent,
            pf_tenant_id_child,
            CAST(ARRAY[pf_tenant_id_parent, pf_tenant_id_child] AS text[]) AS path
        FROM pf_tenant2tenant_map
        WHERE pf_tenant_id_parent = :rootTenantId

        UNION ALL

        SELECT
            m.pf_tenant_id_parent,
            m.pf_tenant_id_child,
            t.path || m.pf_tenant_id_child
        FROM pf_tenant2tenant_map m
        JOIN tenant_path t
            ON m.pf_tenant_id_parent = t.pf_tenant_id_child
        WHERE NOT (m.pf_tenant_id_child = ANY(t.path))
    )
    SELECT path
    FROM tenant_path
    WHERE pf_tenant_id_child = :tenantId
    LIMIT 1;
    """, nativeQuery = true)
	Object findAncestorsTillRoot(@Param("rootTenantId") String rootTenantId,
						  @Param("tenantId") String tenantId);

}