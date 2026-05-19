package org.bel.reports.repo;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import org.bel.reports.entity.ContestReport;

import java.util.List;

@Repository
public interface ContestReportRepo extends JpaRepository<ContestReport, Long> {
    List<ContestReport> findByExamIdentifierAndSubject(String examIdentifier, String subject);
}