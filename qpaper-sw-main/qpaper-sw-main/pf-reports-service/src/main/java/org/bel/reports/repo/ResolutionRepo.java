package org.bel.reports.repo;

import org.bel.reports.dto.ResolutionDTO;
import org.bel.reports.entity.Resolutions;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface ResolutionRepo extends JpaRepository <Resolutions,Long> {

    @Query("""
SELECT new org.bel.reports.dto.ResolutionDTO (r.masterQnCode,r.recommendedDecision,r.remarks)
    From Resolutions r """)
    List<ResolutionDTO> findQuestionNoFromResolutions();

    @Query("""
    SELECT r FROM Resolutions  r
        where r.masterQnCode = :masterQnCode""")
    List < Resolutions> findByMasterQnCode(@Param("masterQnCode") String masterQnCode);
}
