package org.bel.reports.repo;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import org.bel.reports.entity.FinalSubmission;

import java.util.List;

@Repository
public interface FinalSubmissionRepo extends JpaRepository<FinalSubmission, Long> {

    /**
     * Fetches submissions filtered by exam identifier and subject.
     * * @param examIdentifier maps to 'exam_identifier' column
     * @param subject        maps to 'subject' column
     * @return List of matching FinalSubmission records
     */
    List<FinalSubmission> findByExamIdentifierAndSubject(String examIdentifier, String subject);
}