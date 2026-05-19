package org.bel.census.employee.repository;

import org.bel.census.employee.entity.IdentificationParticular;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface IdentificationParticularRepo extends JpaRepository<IdentificationParticular, UUID> {

    @Query("SELECT CASE WHEN COUNT(ip) > 0 THEN true ELSE false END FROM IdentificationParticular ip WHERE ip.lgdCode = :lgdCode")
    boolean existByLgdCode(@Param("lgdCode") Long lgdCode);

}
