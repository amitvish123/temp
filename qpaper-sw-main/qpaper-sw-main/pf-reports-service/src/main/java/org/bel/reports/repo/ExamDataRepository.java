package org.bel.reports.repo;

import org.bel.reports.entity.ExamData;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface ExamDataRepository extends JpaRepository<ExamData, Long> {
    Optional<ExamData> findByExamIdentifier(String examIdentifier);
}