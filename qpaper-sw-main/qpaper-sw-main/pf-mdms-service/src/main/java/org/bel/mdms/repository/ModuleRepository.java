package org.bel.mdms.repository;

import java.util.List;

import org.bel.mdms.entity.Module;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ModuleRepository extends JpaRepository<Module, String>{

	@Query(value = "SELECT DISTINCT m.* FROM pf_module m WHERE "
			+ " (COALESCE(:id, '') = '' OR m.id = :id) "
			+ " LIMIT :count OFFSET :offset", nativeQuery = true)
	List<Module> getByParams( 
			@Param("id") String id,
			@Param("count") Integer count,
			@Param("offset") Integer offset);
}