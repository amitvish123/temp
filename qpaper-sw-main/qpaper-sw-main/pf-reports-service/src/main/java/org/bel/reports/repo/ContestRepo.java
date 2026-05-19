package org.bel.reports.repo;

import org.bel.reports.entity.ContestReport;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ContestRepo extends JpaRepository<ContestReport, Long> {

    @Query(value = "SELECT COUNT(*) FROM contests WHERE master_qn_code = :masterQnCode AND status IN ('SUBMITTED','RESOLVED')",
            nativeQuery = true)
    Long countByMasterQnCode(@Param("masterQnCode") String masterQnCode);
}