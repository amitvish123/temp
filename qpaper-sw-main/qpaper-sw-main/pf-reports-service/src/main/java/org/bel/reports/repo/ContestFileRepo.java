package org.bel.reports.repo;

import org.bel.reports.entity.ContestFile;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ContestFileRepo extends JpaRepository<ContestFile, Integer> {

    @Query(value = """
        SELECT COUNT(DISTINCT cf.file_name)
        FROM contest_files cf
        JOIN contests c ON c.id = cf.contest_id
        WHERE c.master_qn_code = :masterQnCode
        AND c.status IN ('SUBMITTED','RESOLVED')
        """, nativeQuery = true)
    Long countUniqueFilesByMasterQnCode(@Param("masterQnCode") String masterQnCode);
}