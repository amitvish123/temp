package org.bel.reports.repo;

import org.bel.reports.entity.ExpertReview;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface ExpertReviewRepository extends JpaRepository<ExpertReview, Long> {
    List<ExpertReview> findByMasterQnCode(String masterQnCode);
    List<ExpertReview> findByMasterQnCodeIn(List<String> masterQnCodes); // ← add this



}